package com.scope.jobsearch.internal;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Candidature")
class JobApplicationTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    private static JobApplication job(JobApplicationStatus status) {
        return JobApplication.create(OWNER, "Acme", "Dev", "", status, NOW);
    }

    @Nested
    @DisplayName("Création")
    class Create {

        @Test
        @DisplayName("Date la candidature quand elle est envoyée")
        void shouldStampAppliedAtWhenSent() {
            assertThat(job(JobApplicationStatus.APPLIED).getAppliedAt()).contains(NOW);
            assertThat(job(JobApplicationStatus.WISHLIST).getAppliedAt()).isEmpty();
        }

        @Test
        @DisplayName("Complète l'URL en https et accepte une URL vide")
        void shouldNormalizeUrl() {
            assertThat(JobApplication.normalizeUrl(" acme.com/jobs ")).isEqualTo("https://acme.com/jobs");
            assertThat(JobApplication.normalizeUrl("http://acme.com")).isEqualTo("http://acme.com");
            assertThat(JobApplication.normalizeUrl("  ")).isEmpty();
        }

        @Test
        @DisplayName("Exige une entreprise")
        void shouldRequireCompany() {
            assertThatThrownBy(() -> JobApplication.create(OWNER, " ", "Dev", "", JobApplicationStatus.APPLIED, NOW))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Libellé")
    class Title {

        @Test
        @DisplayName("Affiche « Entreprise · Poste », ou l'entreprise seule")
        void shouldDeriveTitle() {
            assertThat(job(JobApplicationStatus.APPLIED).getTitle()).isEqualTo("Acme · Dev");
            assertThat(JobApplication.create(OWNER, "Refus", "", "", JobApplicationStatus.APPLIED, NOW).getTitle())
                    .isEqualTo("Refus");
        }
    }

    @Nested
    @DisplayName("Changement d'étape")
    class MoveTo {

        @Test
        @DisplayName("Date la candidature au premier passage hors « À postuler »")
        void shouldStampAppliedAtOnFirstSend() {
            // Given
            var job = job(JobApplicationStatus.WISHLIST);
            var later = NOW.plus(Duration.ofDays(2));

            // When
            job.moveTo(JobApplicationStatus.APPLIED, later);
            job.moveTo(JobApplicationStatus.INTERVIEW, later.plus(Duration.ofDays(3)));

            // Then
            assertThat(job.getAppliedAt()).contains(later);
            assertThat(job.getLastActivityAt()).isEqualTo(later.plus(Duration.ofDays(3)));
        }

        @Test
        @DisplayName("Seule une candidature refusée est close")
        void shouldBeClosedOnlyWhenRejected() {
            var job = job(JobApplicationStatus.OFFER);
            assertThat(job.isClosed()).isFalse();
            job.moveTo(JobApplicationStatus.REJECTED, NOW);
            assertThat(job.isClosed()).isTrue();
        }
    }

    @Nested
    @DisplayName("Relance")
    class FollowUp {

        @Test
        @DisplayName("Conseille une relance après 7 jours sans mouvement")
        void shouldSuggestFollowUpAfterSevenDays() {
            var job = job(JobApplicationStatus.APPLIED);
            assertThat(job.needsFollowUp(NOW.plus(Duration.ofDays(6)))).isFalse();
            assertThat(job.needsFollowUp(NOW.plus(Duration.ofDays(7)))).isTrue();
        }

        @Test
        @DisplayName("Une relance remet le compteur à zéro")
        void shouldResetAfterFollowUp() {
            // Given
            var job = job(JobApplicationStatus.INTERVIEW);

            // When
            job.recordFollowUp(NOW.plus(Duration.ofDays(8)));

            // Then
            assertThat(job.needsFollowUp(NOW.plus(Duration.ofDays(10)))).isFalse();
        }

        @Test
        @DisplayName("Ne relance ni une offre, ni un refus, ni une candidature à envoyer")
        void shouldNotSuggestFollowUpOutsideWaitingSteps() {
            var later = NOW.plus(Duration.ofDays(30));
            assertThat(job(JobApplicationStatus.OFFER).needsFollowUp(later)).isFalse();
            assertThat(job(JobApplicationStatus.REJECTED).needsFollowUp(later)).isFalse();
            assertThat(job(JobApplicationStatus.WISHLIST).needsFollowUp(later)).isFalse();
        }
    }
}
