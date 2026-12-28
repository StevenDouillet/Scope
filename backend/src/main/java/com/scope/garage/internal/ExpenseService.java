package com.scope.garage.internal;

import com.scope.garage.internal.ExpenseReport.CategoryTotal;
import com.scope.garage.internal.ExpenseReport.PeriodTotal;
import com.scope.garage.internal.LedgerEntry.Origin;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Suivi des dépenses.
 *
 * <p>Le grand livre est reconstitué à chaque lecture : dépenses saisies, coût des entretiens,
 * améliorations réalisées et prix d'achat. Chaque montant n'existe qu'à un seul endroit, il ne
 * peut donc être ni saisi ni compté deux fois.</p>
 */
@Service
class ExpenseService {

    private static final int MONTHS_SHOWN = 12;

    private final ExpenseRepository expenses;
    private final MaintenanceRecordRepository maintenance;
    private final UpgradeRepository upgrades;
    private final VehicleRepository vehicles;
    private final MeterReadingRepository readings;
    private final Clock clock;

    ExpenseService(ExpenseRepository expenses, MaintenanceRecordRepository maintenance, UpgradeRepository upgrades,
            VehicleRepository vehicles, MeterReadingRepository readings, Clock clock) {
        this.expenses = expenses;
        this.maintenance = maintenance;
        this.upgrades = upgrades;
        this.vehicles = vehicles;
        this.readings = readings;
        this.clock = clock;
    }

    /**
     * Filtres du suivi des dépenses, tous facultatifs.
     *
     * @param from premier jour inclus
     * @param to dernier jour inclus
     */
    record Filter(@Nullable ExpenseCategory category, @Nullable LocalDate from, @Nullable LocalDate to) {

        boolean accepts(LedgerEntry entry) {
            return (category == null || category == entry.category())
                    && isWithin(entry.spentOn(), from, to);
        }
    }

    /** Une dépense sans date n'entre dans aucune période, mais compte dans « depuis toujours ». */
    static boolean isWithin(@Nullable LocalDate date, @Nullable LocalDate from, @Nullable LocalDate to) {
        if (date == null) {
            return from == null && to == null;
        }
        return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }

    /**
     * Dépenses filtrées d'un véhicule et statistiques correspondantes.
     *
     * @param today dernier mois du graphique quand la période n'a pas de fin
     */
    @Transactional(readOnly = true)
    ExpenseReport report(UUID ownerId, UUID vehicleId, Filter filter, LocalDate today) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        var ledger = ledger(ownerId, List.of(vehicle));
        var entries = ledger.stream().filter(filter::accepts).toList();
        return new ExpenseReport(entries, runningCost(entries), sum(entries, LedgerEntry::isPurchase),
                byCategory(entries), costPerKm(ownerId, vehicle, ledger),
                byMonth(entries, filter, today), byYear(entries));
    }

    /**
     * Toutes les dépenses des véhicules donnés, des plus récentes aux plus anciennes.
     *
     * @param selected véhicules de l'utilisateur
     */
    List<LedgerEntry> ledger(UUID ownerId, Collection<Vehicle> selected) {
        var ids = selected.stream().map(Vehicle::getId).collect(Collectors.toSet());
        var manual = expenses.findByOwnerId(ownerId).stream()
                .map(e -> new LedgerEntry(Origin.MANUAL, e.getId(), e.getVehicleId(),
                        e.getCategory(), null, e.getTitle(), e.getSupplier(), e.getNotes(), e.getSpentOn(),
                        e.getAmount()));
        var done = maintenance.findByOwnerId(ownerId).stream()
                .filter(m -> isPositive(m.getTotalCost()))
                .map(m -> new LedgerEntry(Origin.MAINTENANCE, m.getId(), m.getVehicleId(),
                        m.getType().expenseCategory(), m.getType(), m.getTitle(),
                        m.getProvider(), null, m.getDoneOn(), Objects.requireNonNull(m.getTotalCost())));
        var improved = upgrades.findByOwnerId(ownerId).stream()
                .filter(u -> u.getStatus() == UpgradeStatus.DONE && isPositive(u.getActualCost()))
                .map(u -> new LedgerEntry(Origin.UPGRADE, u.getId(), u.getVehicleId(),
                        ExpenseCategory.UPGRADE, null, u.getTitle(), u.getSupplier(), null, u.getDoneOn(),
                        Objects.requireNonNull(u.getActualCost())));
        var bought = selected.stream()
                .filter(v -> isPositive(v.getFinance().purchasePrice()))
                .map(v -> new LedgerEntry(Origin.PURCHASE, v.getId(), v.getId(),
                        ExpenseCategory.PURCHASE, null, null, null, null, v.getFinance().purchasedOn(),
                        Objects.requireNonNull(v.getFinance().purchasePrice())));
        return Stream.of(manual, done, improved, bought)
                .flatMap(Function.identity())
                .filter(entry -> ids.contains(entry.vehicleId()))
                .sorted(Comparator.comparing(LedgerEntry::spentOn, Comparator.nullsFirst(Comparator.naturalOrder()))
                        .reversed())
                .toList();
    }

    /** Enregistre une dépense saisie à la main. */
    @Transactional
    UUID create(UUID ownerId, UUID vehicleId, ExpenseDraft draft) {
        var vehicle = vehicles.require(ownerId, vehicleId);
        return expenses.save(new Expense(vehicle, draft, clock.instant())).getId();
    }

    @Transactional
    void update(UUID ownerId, UUID id, ExpenseDraft draft) {
        expenses.require(ownerId, id).update(draft);
    }

    @Transactional
    void delete(UUID ownerId, UUID id) {
        expenses.delete(expenses.require(ownerId, id));
    }

    /** Somme des dépenses, sans l'achat. */
    static BigDecimal runningCost(Collection<LedgerEntry> entries) {
        return sum(entries, entry -> !entry.isPurchase());
    }

    private static List<CategoryTotal> byCategory(Collection<LedgerEntry> entries) {
        return Stream.of(ExpenseCategory.values())
                .map(category -> new CategoryTotal(category,
                        sum(entries, entry -> !entry.isPurchase() && entry.category() == category)))
                .filter(total -> total.total().signum() > 0)
                .sorted(Comparator.comparing(CategoryTotal::total).reversed())
                .toList();
    }

    /** Dépenses hors achat, rapportées à la distance parcourue depuis l'achat. */
    private @Nullable BigDecimal costPerKm(UUID ownerId, Vehicle vehicle, List<LedgerEntry> entries) {
        var current = vehicle.trackedMileageKm();
        if (current == null) {
            return null;
        }
        var start = vehicle.getFinance().purchaseMileageKm();
        if (start == null) {
            start = readings.findByOwnerIdAndVehicleId(ownerId, vehicle.getId()).stream()
                    .map(MeterReading::getMileageKm)
                    .min(Comparator.naturalOrder())
                    .orElse(current);
        }
        var distance = current - start;
        return distance <= 0 ? null : runningCost(entries)
                .divide(BigDecimal.valueOf(distance), 2, RoundingMode.HALF_UP);
    }

    private static List<PeriodTotal> byMonth(List<LedgerEntry> entries, Filter filter, LocalDate today) {
        var last = YearMonth.from(filter.to() != null && filter.to().isBefore(today) ? filter.to() : today);
        var first = last.minusMonths(MONTHS_SHOWN - 1L);
        if (filter.from() != null && YearMonth.from(filter.from()).isAfter(first)) {
            first = YearMonth.from(filter.from());
        }
        List<PeriodTotal> months = new ArrayList<>();
        for (var month = first; !month.isAfter(last); month = month.plusMonths(1)) {
            var current = month;
            months.add(period(current.toString(), entries,
                    entry -> entry.spentOn() != null && YearMonth.from(entry.spentOn()).equals(current)));
        }
        return months;
    }

    private static List<PeriodTotal> byYear(List<LedgerEntry> entries) {
        return entries.stream()
                .filter(entry -> !entry.isPurchase())
                .map(LedgerEntry::spentOn)
                .filter(Objects::nonNull)
                .map(LocalDate::getYear)
                .distinct()
                .sorted()
                .map(year -> period(year.toString(), entries,
                        entry -> entry.spentOn() != null && entry.spentOn().getYear() == year))
                .toList();
    }

    private static PeriodTotal period(String name, List<LedgerEntry> entries, Predicate<LedgerEntry> within) {
        return new PeriodTotal(name, sum(entries, within.and(entry -> !entry.isPurchase())));
    }

    private static BigDecimal sum(Collection<LedgerEntry> entries, Predicate<LedgerEntry> filter) {
        return entries.stream().filter(filter).map(LedgerEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static boolean isPositive(@Nullable BigDecimal amount) {
        return amount != null && amount.signum() > 0;
    }
}
