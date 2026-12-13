package com.scope.jobsearch.internal;

import com.scope.jobsearch.internal.JobApplicationDtos.CreateJobApplicationRequest;
import com.scope.jobsearch.internal.JobApplicationDtos.JobApplicationResponse;
import com.scope.jobsearch.internal.JobApplicationDtos.UpdateJobApplicationRequest;
import com.scope.workitems.WorkItemNotFoundException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Service des candidatures")
class JobApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    @Mock
    private JobApplicationRepository repository;

    private JobApplicationService service;

    @BeforeEach
    void setUp() {
        service = new JobApplicationService(repository, Clock.fixed(NOW, ZoneOffset.UTC));
        given(repository.save(any(JobApplication.class))).willAnswer(invocation -> invocation.getArgument(0));
    }

    private static JobApplication job(String company, JobApplicationStatus status, long daysAgo) {
        return JobApplication.create(OWNER, company, "", "", status, NOW.minus(Duration.ofDays(daysAgo)));
    }

    @Nested
    @DisplayName("Liste")
    class ListApplications {

        @Test
        @DisplayName("Trie par étape, relances d'abord, puis dernier mouvement le plus récent")
        void shouldSortLikeExistingApp() {
            // Given
            given(repository.findByOwnerId(OWNER)).willReturn(List.of(
                    job("Refus", JobApplicationStatus.REJECTED, 1),
                    job("Envie", JobApplicationStatus.WISHLIST, 1),
                    job("Récente", JobApplicationStatus.APPLIED, 1),
                    job("Ancienne", JobApplicationStatus.APPLIED, 3),
                    job("À relancer", JobApplicationStatus.APPLIED, 10),
                    job("Entretien", JobApplicationStatus.INTERVIEW, 2),
                    job("Offre", JobApplicationStatus.OFFER, 5)));

            // When
            var jobs = service.list(OWNER);

            // Then
            assertThat(jobs).extracting(JobApplicationResponse::company).containsExactly(
                    "Offre", "Entretien", "À relancer", "Récente", "Ancienne", "Envie", "Refus");
        }
    }

    @Nested
    @DisplayName("Création")
    class Create {

        @Test
        @DisplayName("Crée une candidature postulée par défaut, datée et au lien complété")
        void shouldCreateAppliedByDefault() {
            // When
            var created = service.create(OWNER, new CreateJobApplicationRequest("Acme", null, "acme.fr/jobs", null));

            // Then
            assertThat(created.status()).isEqualTo(JobApplicationStatus.APPLIED);
            assertThat(created.appliedAt()).isEqualTo(NOW);
            assertThat(created.role()).isEmpty();
            assertThat(created.url()).isEqualTo("https://acme.fr/jobs");
        }

        @Test
        @DisplayName("Ne date pas une candidature à postuler")
        void shouldNotStampWishlist() {
            var created = service.create(OWNER,
                    new CreateJobApplicationRequest("Acme", "Dev", "", JobApplicationStatus.WISHLIST));

            assertThat(created.appliedAt()).isNull();
        }
    }

    @Nested
    @DisplayName("Modification")
    class Update {

        @Test
        @DisplayName("Un changement d'étape compte comme un mouvement")
        void shouldCountStatusChangeAsActivity() {
            // Given
            var existing = job("Acme", JobApplicationStatus.WISHLIST, 10);
            given(repository.findByIdAndOwnerId(existing.getId(), OWNER)).willReturn(Optional.of(existing));

            // When
            var updated = service.update(OWNER, existing.getId(), new UpdateJobApplicationRequest(
                    "Acme", "Dev", "", "Contact : Léa", JobApplicationStatus.APPLIED, LocalDate.parse("2027-01-05")));

            // Then
            assertThat(updated.lastActivityAt()).isEqualTo(NOW);
            assertThat(updated.appliedAt()).isEqualTo(NOW);
            assertThat(updated.notes()).isEqualTo("Contact : Léa");
            assertThat(updated.deadline()).isEqualTo(LocalDate.parse("2027-01-05"));
            verify(repository).flush();
        }

        @Test
        @DisplayName("Modifier les notes ne compte pas comme un mouvement")
        void shouldNotCountEditAsActivity() {
            // Given
            var existing = job("Acme", JobApplicationStatus.APPLIED, 10);
            var before = existing.getLastActivityAt();
            given(repository.findByIdAndOwnerId(existing.getId(), OWNER)).willReturn(Optional.of(existing));

            // When
            var updated = service.update(OWNER, existing.getId(), new UpdateJobApplicationRequest(
                    "Acme", "", "", "Relancé par téléphone ?", JobApplicationStatus.APPLIED, null));

            // Then
            assertThat(updated.lastActivityAt()).isEqualTo(before);
        }

        @Test
        @DisplayName("Signale une candidature introuvable pour l'utilisateur")
        void shouldRejectUnknownApplication() {
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(OWNER, id,
                    new UpdateJobApplicationRequest("a", "", "", "", JobApplicationStatus.APPLIED, null)))
                    .isInstanceOf(WorkItemNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Relance")
    class FollowUp {

        @Test
        @DisplayName("« J'ai relancé » remet à zéro le délai sans changer d'étape")
        void shouldResetDelay() {
            // Given
            var existing = job("Acme", JobApplicationStatus.INTERVIEW, 10);
            given(repository.findByIdAndOwnerId(existing.getId(), OWNER)).willReturn(Optional.of(existing));

            // When
            var updated = service.recordFollowUp(OWNER, existing.getId());

            // Then
            assertThat(updated.lastActivityAt()).isEqualTo(NOW);
            assertThat(updated.status()).isEqualTo(JobApplicationStatus.INTERVIEW);
        }
    }

    @Nested
    @DisplayName("Suppression")
    class Delete {

        @Test
        @DisplayName("Ne supprime rien si la candidature appartient à un autre utilisateur")
        void shouldNotDeleteOthersApplication() {
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(OWNER, id)).isInstanceOf(WorkItemNotFoundException.class);
            verify(repository, never()).delete(any(JobApplication.class));
        }
    }
}
