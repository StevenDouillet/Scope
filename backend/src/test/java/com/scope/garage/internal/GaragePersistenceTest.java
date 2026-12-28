package com.scope.garage.internal;

import com.scope.garage.internal.ExpenseReport.PeriodTotal;
import com.scope.garage.internal.HistoryService.EventType;
import com.scope.garage.internal.HistoryService.HistoryEvent;
import com.scope.garage.internal.LedgerEntry.Origin;
import com.scope.garage.internal.VehicleViews.VehicleCard;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static com.scope.garage.internal.GarageFixtures.NOW;
import static com.scope.garage.internal.GarageFixtures.TODAY;
import static com.scope.garage.internal.GarageFixtures.document;
import static com.scope.garage.internal.GarageFixtures.done;
import static com.scope.garage.internal.GarageFixtures.every;
import static com.scope.garage.internal.GarageFixtures.expense;
import static com.scope.garage.internal.GarageFixtures.once;
import static com.scope.garage.internal.GarageFixtures.sheet;
import static com.scope.garage.internal.GarageFixtures.upgrade;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** Parcours du garage à travers ses services, sur un vrai PostgreSQL (ignoré sans Docker). */
@DataJpaTest(includeFilters = @Filter(type = FilterType.REGEX,
        pattern = "com\\.scope\\.(files|garage)\\.internal\\.[A-Za-z]+Service"))
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import(GaragePersistenceTest.FixedClock.class)
@DisplayName("Parcours du garage en base")
class GaragePersistenceTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    @TestConfiguration
    static class FixedClock {

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private VehicleService vehicles;
    @Autowired
    private MaintenanceService maintenance;
    @Autowired
    private DocumentService documents;
    @Autowired
    private UpgradeService upgrades;
    @Autowired
    private ExpenseService expenses;
    @Autowired
    private HistoryService history;
    @Autowired
    private GarageSummaryService summary;
    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;

    private UUID owner;
    private UUID other;

    @BeforeEach
    void setUp() {
        owner = insertUser();
        other = insertUser();
    }

    private UUID insertUser() {
        var id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO users (id, google_subject, email, created_at, updated_at)
                VALUES (?, ?, ?, now(), now())""", id, id.toString(), id + "@example.com");
        return id;
    }

    private UUID insertFile(UUID fileOwner) {
        var id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO stored_files (id, owner_id, name, content_type, size_bytes, created_at)
                VALUES (?, ?, 'photo.jpg', 'image/jpeg', 3, now())""", id, fileOwner);
        jdbc.update("INSERT INTO stored_file_contents (file_id, content) VALUES (?, ?)", id, new byte[] {1, 2, 3});
        return id;
    }

    /** Écrit en base et oublie les entités : la suite relit vraiment les tables. */
    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }

    private int count(String table) {
        entityManager.flush();
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private ExpenseReport report(UUID vehicleId, @Nullable String from, @Nullable String to) {
        return expenses.report(owner, vehicleId, new ExpenseService.Filter(null,
                from == null ? null : LocalDate.parse(from), to == null ? null : LocalDate.parse(to)), TODAY);
    }

    @Nested
    @DisplayName("Véhicules")
    class Vehicles {

        @Test
        @DisplayName("Relit une fiche complète, avec les suivis proposés par l'usage")
        void shouldReloadFullSheet() {
            // Given
            var full = new VehicleSheet(
                    new VehicleIdentity(" La Bleue ", "BMW", "M2", "Competition", 2019, "Bleu", "AB-123-CD", "WBS1"),
                    new VehicleSpecs(410, Fuel.FLEX_FUEL, Gearbox.DUAL_CLUTCH, Drivetrain.REAR),
                    new VehicleFinance(LocalDate.parse("2024-03-01"), new BigDecimal("52000.00"), 30_000, null, null,
                            null),
                    VehicleUsage.MIXED, VehicleCondition.UNDER_WORK, null,
                    45_000, "Notes");

            // When
            var id = vehicles.create(owner, full, TODAY);
            reload();
            var details = vehicles.details(owner, id, TODAY);

            // Then
            assertThat(details.card().name()).isEqualTo("La Bleue");
            assertThat(details.specs()).isEqualTo(full.specs());
            assertThat(details.finance()).isEqualTo(full.finance());
            assertThat(details.card().features()).isEqualTo(VehicleUsage.MIXED.defaultFeatures());
            assertThat(details.card().mileageKm()).isEqualTo(45_000);
            assertThat(details.card().licensePlate()).isEqualTo("AB-123-CD");
            assertThat(details.card().powerHp()).isEqualTo(410);
            assertThat(details.card().status()).isEqualTo(VehicleStatus.UP_TO_DATE);
        }

        @Test
        @DisplayName("Marque, modèle et usage suffisent ; une voiture de circuit n'a aucun suivi administratif")
        void shouldCreateWithMinimum() {
            var id = vehicles.create(owner, sheet(VehicleUsage.TRACK, null), TODAY);
            reload();
            var details = vehicles.details(owner, id, TODAY);

            assertThat(details.card().name()).isEqualTo("BMW M2");
            assertThat(details.specs()).isNotNull();
            assertThat(details.card().mileageKm()).isNull();
            assertThat(details.paperwork()).isEmpty();
        }

        @Test
        @DisplayName("Liste tout, vendus puis archivés à la fin et sans alerte")
        void shouldListEveryVehicle() {
            // Given
            var archived = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            vehicles.setArchived(owner, archived, true);
            var road = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var track = vehicles.create(owner, sheet(VehicleUsage.TRACK, null), TODAY);
            var sold = vehicles.create(owner, sheet("Audi", "TT", VehicleUsage.ROAD, null,
                    new VehicleFinance(null, null, null, null, LocalDate.parse("2026-05-01"), null)), TODAY);
            for (var id : List.of(road, sold, archived)) {
                maintenance.createSchedule(owner, id, once(MaintenanceType.SERVICE, "2026-12-01", null));
            }
            reload();

            // When / Then
            var cards = vehicles.list(owner, TODAY);
            assertThat(cards).extracting(VehicleCard::id).containsExactlyInAnyOrder(road, track, sold, archived)
                    .endsWith(sold, archived);
            assertThat(cards).filteredOn(card -> card.status() == VehicleStatus.OVERDUE).extracting(VehicleCard::id)
                    .containsExactly(road);
            assertThat(summary.alerts(owner, TODAY)).extracting(DueItem::vehicleId).containsExactly(road);
        }

        @Test
        @DisplayName("Un second relevé du jour corrige le premier")
        void shouldCorrectReadingOfTheDay() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, 45_000), TODAY);
            vehicles.updateMileage(owner, id, 450_000, TODAY.plusDays(1));

            // When
            vehicles.updateMileage(owner, id, 45_800, TODAY.plusDays(1));
            reload();

            // Then
            assertThat(vehicles.details(owner, id, TODAY).card().mileageKm()).isEqualTo(45_800);
            assertThat(history.history(owner, id, EventType.MILEAGE)).extracting(event -> event.mileageKm())
                    .containsExactly(45_800, 45_000);
        }

        @Test
        @DisplayName("N'est ni lisible ni modifiable par un autre utilisateur")
        void shouldIsolateOwners() {
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var service = done(MaintenanceType.SERVICE, "2026-12-01", null, null);
            reload();

            assertThat(vehicles.list(other, TODAY)).isEmpty();
            assertThatThrownBy(() -> vehicles.details(other, id, TODAY))
                    .isInstanceOf(GarageItemNotFoundException.class);
            assertThatThrownBy(() -> maintenance.create(other, id, null, service))
                    .isInstanceOf(GarageItemNotFoundException.class);
            assertThatThrownBy(() -> vehicles.delete(other, id)).isInstanceOf(GarageItemNotFoundException.class);
        }

        @Test
        @DisplayName("Sa suppression emporte tout son historique et ses fichiers")
        void shouldDeleteEverything() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, 10), TODAY);
            vehicles.setPhoto(owner, id, insertFile(owner));
            maintenance.create(owner, id, null, done(MaintenanceType.SERVICE, "2026-12-01", null, "100"));
            documents.create(owner, id, document(DocumentKind.INSURANCE, "2027-01-01", 30));
            reload();

            // When
            vehicles.delete(owner, id);

            // Then
            assertThat(count("garage_vehicles")).isZero();
            assertThat(count("garage_maintenance")).isZero();
            assertThat(count("garage_documents")).isZero();
            assertThat(count("stored_file_contents")).isZero();
        }
    }

    @Nested
    @DisplayName("Isolation entre utilisateurs")
    class Isolation {

        private UUID vehicle;

        @BeforeEach
        void setUp() {
            vehicle = vehicles.create(owner, sheet(VehicleUsage.ROAD, 10_000), TODAY);
        }

        private void assertAllHidden(ThrowingCallable... calls) {
            assertThat(calls).allSatisfy(call ->
                    assertThatThrownBy(call).isInstanceOf(GarageItemNotFoundException.class));
        }

        @Test
        @DisplayName("Un autre utilisateur ne peut ni modifier ni alimenter le véhicule")
        void shouldProtectVehicle() {
            // Given
            var changes = sheet(VehicleUsage.TRACK, 1);
            var record = done(MaintenanceType.SERVICE, "2026-12-01", null, null);
            var schedule = once(MaintenanceType.SERVICE, "2027-01-01", null);
            var insurance = document(DocumentKind.INSURANCE, null, null);
            var idea = upgrade("Échappement", UpgradeStatus.IDEA, null, null);
            var cost = expense(ExpenseCategory.INSURANCE, "Assurance", "10", "2026-12-01");
            var everything = new ExpenseService.Filter(null, null, null);

            // When / Then
            assertAllHidden(
                    () -> vehicles.update(other, vehicle, changes, TODAY),
                    () -> vehicles.updateMileage(other, vehicle, 20_000, TODAY),
                    () -> vehicles.setArchived(other, vehicle, true),
                    () -> vehicles.setPhoto(other, vehicle, null),
                    () -> maintenance.create(other, vehicle, null, record),
                    () -> maintenance.createSchedule(other, vehicle, schedule),
                    () -> documents.create(other, vehicle, insurance),
                    () -> upgrades.create(other, vehicle, idea),
                    () -> expenses.create(other, vehicle, cost),
                    () -> expenses.report(other, vehicle, everything, TODAY),
                    () -> history.history(other, vehicle, null));
            assertThat(summary.summary(other, TODAY).vehicleCount()).isZero();
        }

        @Test
        @DisplayName("Un autre utilisateur ne peut ni lire, ni modifier, ni supprimer les éléments du véhicule")
        void shouldProtectItems() {
            // Given
            var recordDraft = done(MaintenanceType.SERVICE, "2026-12-01", null, null);
            var scheduleDraft = once(MaintenanceType.SERVICE, "2026-12-01", null);
            var documentDraft = document(DocumentKind.INSURANCE, "2026-12-20", 30);
            var upgradeDraft = upgrade("Échappement", UpgradeStatus.IDEA, null, null);
            var expenseDraft = expense(ExpenseCategory.INSURANCE, "Assurance", "10", "2026-12-01");
            var record = maintenance.create(owner, vehicle, null, recordDraft);
            var schedule = maintenance.createSchedule(owner, vehicle, scheduleDraft);
            var document = documents.create(owner, vehicle, documentDraft);
            var upgrade = upgrades.create(owner, vehicle, upgradeDraft);
            var expense = expenses.create(owner, vehicle, expenseDraft);
            reload();

            // When / Then
            assertAllHidden(
                    () -> maintenance.update(other, record, recordDraft),
                    () -> maintenance.delete(other, record),
                    () -> maintenance.updateSchedule(other, schedule, scheduleDraft),
                    () -> maintenance.snoozeSchedule(other, schedule, TODAY.plusDays(7)),
                    () -> maintenance.setScheduleActive(other, schedule, false),
                    () -> maintenance.completeSchedule(other, schedule, TODAY),
                    () -> maintenance.deleteSchedule(other, schedule),
                    () -> documents.update(other, document, documentDraft),
                    () -> documents.snooze(other, document, TODAY.plusDays(7)),
                    () -> documents.delete(other, document),
                    () -> upgrades.update(other, upgrade, upgradeDraft),
                    () -> upgrades.changeStatus(other, upgrade, UpgradeStatus.DONE),
                    () -> upgrades.delete(other, upgrade),
                    () -> expenses.update(other, expense, expenseDraft),
                    () -> expenses.delete(other, expense),
                    () -> maintenance.list(other, vehicle),
                    () -> maintenance.schedules(other, vehicle, TODAY),
                    () -> documents.list(other, vehicle, TODAY),
                    () -> upgrades.board(other, vehicle));
            assertThat(summary.alerts(other, TODAY)).isEmpty();
            assertThat(summary.alerts(owner, TODAY)).hasSize(2);
        }
    }

    @Nested
    @DisplayName("Photo")
    class Photo {

        @Test
        @DisplayName("Garde une seule photo : la nouvelle remplace et supprime l'ancienne")
        void shouldReplacePhoto() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var first = insertFile(owner);
            var second = insertFile(owner);
            vehicles.setPhoto(owner, id, first);
            reload();

            // When / Then
            vehicles.setPhoto(owner, id, second);
            reload();
            assertThat(vehicles.details(owner, id, TODAY).card().photoId()).isEqualTo(second);
            assertThat(count("stored_files")).isEqualTo(1);

            vehicles.setPhoto(owner, id, null);
            reload();
            assertThat(vehicles.details(owner, id, TODAY).photo()).isNull();
            assertThat(count("stored_files")).isZero();
        }

        @Test
        @DisplayName("Ignore le fichier d'un autre utilisateur ou déjà rattaché ailleurs")
        void shouldIgnoreForeignFiles() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var second = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var mine = insertFile(owner);
            vehicles.setPhoto(owner, id, mine);
            reload();

            // When
            vehicles.setPhoto(owner, second, insertFile(other));
            vehicles.setPhoto(owner, second, mine);
            reload();

            // Then
            assertThat(vehicles.details(owner, second, TODAY).photo()).isNull();
            assertThat(vehicles.details(owner, id, TODAY).card().photoId()).isEqualTo(mine);
        }
    }

    @Nested
    @DisplayName("Entretiens")
    class Maintenance {

        @Test
        @DisplayName("Une seule saisie avance le kilométrage, compte la dépense et prépare l'échéance suivante")
        void shouldCompleteEverythingAtOnce() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, 49_500), TODAY);
            var schedule = maintenance.createSchedule(owner, id,
                    every(MaintenanceType.ENGINE_OIL, 12, 10_000, "2025-12-20", 40_000));
            assertThat(summary.summary(owner, TODAY).dueSoon()).isEqualTo(1);

            // When
            maintenance.create(owner, id, schedule,
                    done(MaintenanceType.ENGINE_OIL, "2026-12-14", 49_800, "180.50"));
            reload();

            // Then
            var details = vehicles.details(owner, id, TODAY);
            assertThat(details.card().mileageKm()).isEqualTo(49_800);
            assertThat(details.card().status()).isEqualTo(VehicleStatus.UP_TO_DATE);
            assertThat(details.dueItems()).singleElement().satisfies(next -> {
                assertThat(next.dueKm()).isEqualTo(59_800);
                assertThat(next.dueOn()).isEqualTo("2027-12-14");
            });
            assertThat(details.card().spentThisYear()).isEqualByComparingTo("180.50");
            assertThat(details.consumables()).extracting(VehicleViews.Consumable::type)
                    .containsExactly(MaintenanceType.ENGINE_OIL);
            assertThat(history.history(owner, id, EventType.MAINTENANCE)).hasSize(1);
            assertThat(summary.alerts(owner, TODAY)).isEmpty();
        }

        @Test
        @DisplayName("Un entretien ancien ne fait pas reculer le kilométrage")
        void shouldNotLowerMileage() {
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, 49_500), TODAY);

            maintenance.create(owner, id, null, done(MaintenanceType.TYRES, "2024-01-01", 20_000, null));

            assertThat(vehicles.details(owner, id, TODAY).card().mileageKm()).isEqualTo(49_500);
        }

        @Test
        @DisplayName("Supprimer l'entretien ramène l'échéance à la réalisation précédente")
        void shouldRollBackSchedule() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, 30_000), TODAY);
            var schedule = maintenance.createSchedule(owner, id,
                    every(MaintenanceType.BRAKE_FLUID, 12, null, null, null));
            maintenance.create(owner, id, schedule, done(MaintenanceType.BRAKE_FLUID, "2025-11-01", null, null));
            var latest = maintenance.create(owner, id, schedule,
                    done(MaintenanceType.BRAKE_FLUID, "2026-11-01", null, null));
            assertThat(maintenance.schedules(owner, id, TODAY).getFirst().dueOn()).isEqualTo("2027-11-01");

            // When
            maintenance.delete(owner, latest);
            reload();

            // Then
            assertThat(maintenance.schedules(owner, id, TODAY).getFirst().dueOn()).isEqualTo("2026-11-01");
        }

        @Test
        @DisplayName("Une échéance unique disparaît une fois faite et revient si l'entretien est supprimé")
        void shouldReopenSingleSchedule() {
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var schedule = maintenance.createSchedule(owner, id, once(MaintenanceType.TIMING, "2027-01-01", null));
            var record = maintenance.create(owner, id, schedule,
                    done(MaintenanceType.TIMING, "2026-12-14", null, "900"));
            assertThat(maintenance.schedules(owner, id, TODAY)).isEmpty();

            maintenance.delete(owner, record);

            assertThat(maintenance.schedules(owner, id, TODAY)).hasSize(1);
        }

        @Test
        @DisplayName("Supprimer l'échéance conserve les entretiens")
        void shouldKeepRecordsWhenScheduleIsDeleted() {
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var schedule = maintenance.createSchedule(owner, id,
                    every(MaintenanceType.SERVICE, 12, null, null, null));
            maintenance.create(owner, id, schedule, done(MaintenanceType.SERVICE, "2026-12-14", null, null));
            reload();

            maintenance.deleteSchedule(owner, schedule);
            reload();

            assertThat(maintenance.list(owner, id)).singleElement()
                    .satisfies(record -> assertThat(record.scheduleId()).isNull());
        }

        @Test
        @DisplayName("Additionne pièces et main-d'œuvre quand le total n'est pas saisi")
        void shouldSumCosts() {
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);

            maintenance.create(owner, id, null, new MaintenanceDraft(MaintenanceType.BRAKES, null, null, TODAY, null,
                    true, null, "Ferodo DS2500", new BigDecimal("220"), new BigDecimal("80.40"), null, null, null));

            assertThat(maintenance.list(owner, id).getFirst().totalCost()).isEqualByComparingTo("300.40");
        }

        @Test
        @DisplayName("Rappel terminé, échéance désactivée ou document reporté : plus d'alerte")
        void shouldSilenceAlerts() {
            // Given
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            var reminder = maintenance.createSchedule(owner, id, once(MaintenanceType.REMINDER, "2026-12-15", null));
            var service = maintenance.createSchedule(owner, id, once(MaintenanceType.SERVICE, "2026-12-15", null));
            var paper = documents.create(owner, id, document(DocumentKind.INSURANCE, "2026-12-20", 30));
            assertThat(summary.alerts(owner, TODAY)).hasSize(3);

            // When
            maintenance.completeSchedule(owner, reminder, TODAY);
            maintenance.setScheduleActive(owner, service, false);
            documents.snooze(owner, paper, TODAY.plusDays(3));

            // Then
            assertThat(summary.alerts(owner, TODAY)).isEmpty();
            assertThat(maintenance.list(owner, id)).isEmpty();
            assertThat(summary.alerts(owner, TODAY.plusDays(3))).extracting(DueItem::id).containsExactly(paper);
        }
    }

    @Nested
    @DisplayName("Dépenses")
    class Expenses {

        private UUID id;

        @BeforeEach
        void spend() {
            id = vehicles.create(owner, sheet("Audi", "RS6", VehicleUsage.ROAD, 30_000, new VehicleFinance(
                    LocalDate.parse("2025-06-01"), new BigDecimal("60000"), 20_000, null, null, null)), TODAY);
            maintenance.create(owner, id, null, done(MaintenanceType.ENGINE_OIL, "2026-02-10", null, "250"));
            maintenance.create(owner, id, null, done(MaintenanceType.REPAIR, "2025-09-10", null, "750"));
            upgrades.create(owner, id, upgrade("Échappement", UpgradeStatus.DONE, "2000", "1800"));
            upgrades.create(owner, id, upgrade("Jantes", UpgradeStatus.TO_BUY, "3000", null));
            upgrades.create(owner, id, upgrade("Volant", UpgradeStatus.ABANDONED, "900", null));
            expenses.create(owner, id, expense(ExpenseCategory.INSURANCE, "Assurance", "1000", "2026-01-05"));
            reload();
        }

        @Test
        @DisplayName("Réunit saisies, entretiens, améliorations réalisées et achat, chacun compté une fois")
        void shouldBuildLedgerWithoutDuplicates() {
            var report = report(id, null, null);

            assertThat(report.entries()).extracting(LedgerEntry::origin, LedgerEntry::category)
                    .containsExactly(
                            tuple(Origin.UPGRADE, ExpenseCategory.UPGRADE),
                            tuple(Origin.MAINTENANCE, ExpenseCategory.MAINTENANCE),
                            tuple(Origin.MANUAL, ExpenseCategory.INSURANCE),
                            tuple(Origin.MAINTENANCE, ExpenseCategory.REPAIR),
                            tuple(Origin.PURCHASE, ExpenseCategory.PURCHASE));
            assertThat(report.purchase()).isEqualByComparingTo("60000");
            assertThat(report.total()).isEqualByComparingTo("3800");
            assertThat(report.byCategory()).extracting(total -> total.category())
                    .containsExactly(ExpenseCategory.UPGRADE, ExpenseCategory.INSURANCE, ExpenseCategory.REPAIR,
                            ExpenseCategory.MAINTENANCE);
            assertThat(report.costPerKm()).isEqualByComparingTo("0.38");
        }

        @Test
        @DisplayName("Filtre par période et détaille les mois sans trou")
        void shouldFilterByPeriod() {
            var report = report(id, "2026-01-01", "2026-12-31");

            assertThat(report.total()).isEqualByComparingTo("3050");
            assertThat(report.byMonth()).hasSize(12).extracting(PeriodTotal::period).startsWith("2026-01")
                    .endsWith("2026-12");
            assertThat(report.byMonth().get(1).total()).isEqualByComparingTo("250");
            assertThat(report.byYear()).extracting(PeriodTotal::period).containsExactly("2026");
        }

        @Test
        @DisplayName("Ne compte que les dépenses du véhicule demandé")
        void shouldKeepVehiclesApart() {
            var second = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            expenses.create(owner, second, expense(ExpenseCategory.INSURANCE, "Assurance", "400", "2026-01-05"));

            assertThat(report(second, null, null).total()).isEqualByComparingTo("400");
            assertThat(report(id, null, null).total()).isEqualByComparingTo("3800");
            assertThat(vehicles.details(owner, id, TODAY).card().spentThisYear()).isEqualByComparingTo("3050");
            assertThat(summary.summary(owner, TODAY).vehicleCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("L'historique rassemble tous les événements sans doubler les coûts")
        void shouldBuildHistory() {
            assertThat(history.history(owner, id, null)).extracting(HistoryEvent::type)
                    .containsExactlyInAnyOrder(EventType.PURCHASE, EventType.MILEAGE, EventType.MAINTENANCE,
                            EventType.REPAIR, EventType.UPGRADE, EventType.EXPENSE);
        }
    }

    @Nested
    @DisplayName("Améliorations")
    class Upgrades {

        @Test
        @DisplayName("Réalisée, elle prend la date du jour ; rouverte, elle quitte les dépenses")
        void shouldFollowStatus() {
            var id = vehicles.create(owner, sheet(VehicleUsage.TRACK, null), TODAY);
            var upgrade = upgrades.create(owner, id, upgrade("Arceau", UpgradeStatus.IDEA, "1500", "1400"));

            upgrades.changeStatus(owner, upgrade, UpgradeStatus.DONE);
            assertThat(upgrades.board(owner, id).upgrades().getFirst().doneOn()).isEqualTo(TODAY);
            assertThat(upgrades.board(owner, id).spent()).isEqualByComparingTo("1400");

            upgrades.changeStatus(owner, upgrade, UpgradeStatus.IN_PROGRESS);
            assertThat(upgrades.board(owner, id).plannedBudget()).isEqualByComparingTo("1500");
            assertThat(report(id, null, null).entries()).isEmpty();
        }

        @Test
        @DisplayName("Garde l'ordre choisi dans une colonne")
        void shouldKeepOrder() {
            var id = vehicles.create(owner, sheet(VehicleUsage.TRACK, null), TODAY);
            var a = upgrades.create(owner, id, upgrade("A", UpgradeStatus.IDEA, null, null));
            var b = upgrades.create(owner, id, upgrade("B", UpgradeStatus.IDEA, null, null));

            upgrades.reorder(owner, List.of(b, a));
            reload();

            assertThat(upgrades.board(owner, id).upgrades()).extracting(UpgradeService.UpgradeView::title)
                    .containsExactly("B", "A");
        }
    }

    @Nested
    @DisplayName("Suivi administratif")
    class PaperworkOverview {

        @Test
        @DisplayName("Signale ce qui manque et l'échéance du document en vigueur")
        void shouldDescribePaperwork() {
            var id = vehicles.create(owner, sheet(VehicleUsage.ROAD, null), TODAY);
            documents.create(owner, id, document(DocumentKind.INSURANCE, "2026-01-01", 30));
            documents.create(owner, id, document(DocumentKind.INSURANCE, "2027-11-01", 30));
            maintenance.createSchedule(owner, id, once(MaintenanceType.INSPECTION, "2027-01-02", null));
            reload();

            assertThat(vehicles.details(owner, id, TODAY).paperwork())
                    .extracting(p -> p.feature(), p -> p.expiresOn(), p -> p.level())
                    .containsExactly(
                            tuple(VehicleFeature.REGISTRATION, null, null),
                            tuple(VehicleFeature.INSURANCE, LocalDate.parse("2027-11-01"), AlertLevel.OK),
                            tuple(VehicleFeature.INSPECTION, LocalDate.parse("2027-01-02"), AlertLevel.DUE_SOON));
        }
    }
}
