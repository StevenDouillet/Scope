package com.scope.energy.internal;

import com.scope.energy.internal.Tariff.Range;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

/** Compteur suivi par un utilisateur. Son jeton est un secret : il ne sort pas du module. */
@Entity
@Table(name = "energy_meters")
class EnergyMeter implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(name = "point_id", nullable = false, updatable = false)
    private String pointId;

    @Column(name = "token", nullable = false)
    private String token;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure")
    private @Nullable EnergyFailure failure;

    @Column(name = "price")
    private @Nullable BigDecimal price;

    @Column(name = "off_peak_price")
    private @Nullable BigDecimal offPeakPrice;

    @Column(name = "off_peak_ranges")
    private @Nullable String offPeakRanges;

    @Column(name = "monthly_fee")
    private @Nullable BigDecimal monthlyFee;

    @Transient
    private boolean stored;

    /** Réservé à JPA. */
    protected EnergyMeter() {
    }

    EnergyMeter(UUID ownerId, String pointId, String token, Instant now) {
        this.id = UUID.randomUUID();
        this.ownerId = ownerId;
        this.pointId = pointId;
        this.token = token;
        this.createdAt = now;
        this.attemptedAt = now;
    }

    void replaceToken(String newToken) {
        this.token = newToken;
    }

    /** Note une lecture ; {@code reason} est absente si elle a réussi. */
    void attempted(Instant now, @Nullable EnergyFailure reason) {
        this.attemptedAt = now;
        this.failure = reason;
    }

    void changeTariff(Tariff tariff) {
        this.price = tariff.price();
        this.offPeakPrice = tariff.offPeakPrice();
        this.offPeakRanges = tariff.offPeakRanges().isEmpty() ? null : tariff.offPeakRanges().stream()
                .map(range -> range.start() + "-" + range.end())
                .collect(Collectors.joining(","));
        this.monthlyFee = tariff.monthlyFee();
    }

    /** Tarif saisi, ou {@code null} s'il ne l'est pas encore. */
    @Nullable Tariff tariff() {
        if (price == null || monthlyFee == null) {
            return null;
        }
        var ranges = offPeakRanges == null ? List.<Range>of() : Stream.of(offPeakRanges.split(","))
                .map(text -> text.split("-"))
                .map(bounds -> new Range(LocalTime.parse(bounds[0]), LocalTime.parse(bounds[1])))
                .toList();
        return new Tariff(price, offPeakPrice, ranges, monthlyFee);
    }

    @PostLoad
    @PostPersist
    void markStored() {
        this.stored = true;
    }

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return !stored;
    }

    String getPointId() {
        return pointId;
    }

    String getToken() {
        return token;
    }

    Instant getAttemptedAt() {
        return attemptedAt;
    }

    @Nullable EnergyFailure getFailure() {
        return failure;
    }
}
