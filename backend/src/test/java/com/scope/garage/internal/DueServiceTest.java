package com.scope.garage.internal;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.scope.garage.internal.GarageFixtures.NOW;
import static com.scope.garage.internal.GarageFixtures.TODAY;
import static com.scope.garage.internal.GarageFixtures.document;
import static com.scope.garage.internal.GarageFixtures.every;
import static com.scope.garage.internal.GarageFixtures.once;
import static com.scope.garage.internal.GarageFixtures.vehicle;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Échéances du garage")
class DueServiceTest {

    private static MaintenanceSchedule schedule(Vehicle vehicle, ScheduleDraft draft) {
        return new MaintenanceSchedule(vehicle, draft, TODAY, NOW);
    }

    private static DueItem stateOf(Vehicle vehicle, ScheduleDraft draft) {
        return DueService.stateOf(schedule(vehicle, draft), vehicle, TODAY).orElseThrow();
    }

    @Nested
    @DisplayName("Récurrence")
    class Recurrence {

        @Test
        @DisplayName("Combine kilomètres et mois : le premier seuil atteint l'emporte")
        void shouldTriggerOnFirstCriterion() {
            // Given : 10 000 km ou 12 mois, faite à 40 000 km il y a deux mois.
            var draft = every(MaintenanceType.ENGINE_OIL, 12, 10_000, "2026-10-14", 40_000);

            // When
            var far = stateOf(vehicle(VehicleUsage.ROAD, 45_000), draft);
            var soon = stateOf(vehicle(VehicleUsage.ROAD, 49_150), draft);
            var late = stateOf(vehicle(VehicleUsage.ROAD, 50_001), draft);

            // Then
            assertThat(far.level()).isEqualTo(AlertLevel.OK);
            assertThat(far.dueOn()).isEqualTo("2027-10-14");
            assertThat(soon.level()).isEqualTo(AlertLevel.DUE_SOON);
            assertThat(soon.remainingKm()).isEqualTo(850);
            assertThat(late.level()).isEqualTo(AlertLevel.OVERDUE);
            assertThat(late.remainingDays()).isPositive();
        }

        @Test
        @DisplayName("Repart pour un tour après une réalisation et lève le report")
        void shouldRollOverWhenCompleted() {
            // Given
            var car = vehicle(VehicleUsage.ROAD, 50_000);
            var schedule = schedule(car, every(MaintenanceType.ENGINE_OIL, 12, 10_000, "2025-12-01", 40_000));
            schedule.snooze(TODAY.plusDays(7));

            // When
            schedule.complete(TODAY, 50_200);

            // Then
            assertThat(schedule.getDueOn()).isEqualTo("2027-12-14");
            assertThat(schedule.getDueKm()).isEqualTo(60_200);
            assertThat(schedule.getSnoozedUntil()).isNull();
            assertThat(schedule.isWatched()).isTrue();
        }

        @Test
        @DisplayName("Sans dernière fois, part d'aujourd'hui et du kilométrage actuel")
        void shouldStartFromNow() {
            // When
            var schedule = schedule(vehicle(VehicleUsage.ROAD, 12_000),
                    every(MaintenanceType.ENGINE_OIL, 12, 10_000, null, null));

            // Then
            assertThat(schedule.getDueOn()).isEqualTo("2027-12-14");
            assertThat(schedule.getDueKm()).isEqualTo(22_000);
        }
    }

    @Nested
    @DisplayName("Échéance unique")
    class Single {

        @Test
        @DisplayName("Est à prévoir le jour même et en retard ensuite")
        void shouldBeOverdueAfterItsDay() {
            var car = vehicle(VehicleUsage.ROAD, null);

            var sameDay = stateOf(car, once(MaintenanceType.SERVICE, "2026-12-14", null));
            var late = stateOf(car, once(MaintenanceType.SERVICE, "2026-12-10", null));

            assertThat(sameDay.level()).isEqualTo(AlertLevel.DUE_SOON);
            assertThat(late.level()).isEqualTo(AlertLevel.OVERDUE);
            assertThat(late.remainingDays()).isEqualTo(-4);
        }

        @Test
        @DisplayName("Se termine à la réalisation")
        void shouldCompleteOnce() {
            var car = vehicle(VehicleUsage.ROAD, null);
            var schedule = schedule(car, once(MaintenanceType.SERVICE, "2026-12-10", null));

            schedule.complete(TODAY, null);

            assertThat(schedule.isWatched()).isFalse();
        }

        @Test
        @DisplayName("Refuse une échéance sans critère")
        void shouldRequireACriterion() {
            var car = vehicle(VehicleUsage.ROAD, null);

            assertThatThrownBy(() -> schedule(car, once(MaintenanceType.SERVICE, null, null)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Suivis du véhicule")
    class Features {

        @Test
        @DisplayName("Une voiture de circuit n'a aucune alerte administrative ni kilométrique")
        void shouldIgnoreUntrackedCriteria() {
            // Given
            var track = vehicle(VehicleUsage.TRACK, 90_000);
            var inspection = schedule(track, once(MaintenanceType.INSPECTION, "2026-01-01", null));
            var byMileage = schedule(track, once(MaintenanceType.ENGINE_OIL, null, 10_000));
            var insurance = new VehicleDocument(track, document(DocumentKind.INSURANCE, "2026-01-01", 30), NOW);

            // When / Then
            assertThat(DueService.stateOf(inspection, track, TODAY)).isEmpty();
            assertThat(DueService.stateOf(byMileage, track, TODAY)).isEmpty();
            assertThat(DueService.stateOf(insurance, track, TODAY)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Report")
    class Snooze {

        @Test
        @DisplayName("Masque l'alerte jusqu'à la date choisie, sans déclarer le véhicule à jour")
        void shouldHideAlertUntilDate() {
            // Given
            var car = vehicle(VehicleUsage.ROAD, null);
            var schedule = schedule(car, once(MaintenanceType.SERVICE, "2026-12-10", null));
            var until = LocalDate.parse("2026-12-20");
            schedule.snooze(until);

            // When
            var during = DueService.stateOf(schedule, car, TODAY).orElseThrow();
            var after = DueService.stateOf(schedule, car, until).orElseThrow();

            // Then
            assertThat(during.isAlert()).isFalse();
            assertThat(during.effectiveLevel()).isEqualTo(AlertLevel.DUE_SOON);
            assertThat(after.isAlert()).isTrue();
        }
    }

    @Nested
    @DisplayName("Documents")
    class Documents {

        @Test
        @DisplayName("Alerte selon le rappel choisi, jamais sans rappel")
        void shouldAlertWithinReminder() {
            var car = vehicle(VehicleUsage.ROAD, null);
            var soon = new VehicleDocument(car, document(DocumentKind.INSPECTION, "2027-01-01", 30), NOW);
            var silent = new VehicleDocument(car, document(DocumentKind.INSPECTION, "2027-01-01", null), NOW);

            assertThat(DueService.stateOf(soon, car, TODAY).orElseThrow().remainingDays()).isEqualTo(18);
            assertThat(DueService.stateOf(silent, car, TODAY)).isEmpty();
        }

        @Test
        @DisplayName("Une assurance renouvelée remplace l'ancienne")
        void shouldKeepLatestAdministrativeDocument() {
            var car = vehicle(VehicleUsage.ROAD, null);
            var old = new VehicleDocument(car, document(DocumentKind.INSURANCE, "2026-06-01", 30), NOW);
            var renewed = new VehicleDocument(car, document(DocumentKind.INSURANCE, "2027-06-01", 30), NOW);
            var certificate = new VehicleDocument(car, document(DocumentKind.CERTIFICATE, "2026-06-01", 30), NOW);

            assertThat(DueService.currentDocuments(List.of(renewed, old, certificate)))
                    .containsExactlyInAnyOrder(renewed, certificate);
        }
    }
}
