package com.scope.projects.internal;

import com.scope.projects.internal.ProjectDtos.CreateProjectRequest;
import com.scope.projects.internal.ProjectDtos.ProjectResponse;
import com.scope.projects.internal.ProjectDtos.SubtaskPayload;
import com.scope.projects.internal.ProjectDtos.UpdateProjectRequest;
import com.scope.workitems.ItemTag;
import com.scope.workitems.TagIndex;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.WorkItemNotFoundException;
import java.time.Clock;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Service des projets")
class ProjectServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final UUID OWNER = UUID.randomUUID();

    @Mock
    private ProjectRepository repository;
    @Mock
    private TagIndexService tagIndexService;

    private ProjectService service;

    @BeforeEach
    void setUp() {
        service = new ProjectService(repository, tagIndexService, Clock.fixed(NOW, ZoneOffset.UTC));
        given(tagIndexService.indexFor(OWNER)).willReturn(TagIndex.build(List.of("Scope web", "Scope mobile")));
        given(repository.save(any(Project.class))).willAnswer(invocation -> invocation.getArgument(0));
    }

    private static Project project(String title, ProjectStatus status, long ageSeconds) {
        return Project.create(OWNER, title, status, NOW.minusSeconds(ageSeconds));
    }

    @Nested
    @DisplayName("Liste")
    class ListProjects {

        @Test
        @DisplayName("Trie en cours, idées, en pause, finis, puis du plus ancien au plus récent")
        void shouldSortLikeExistingApp() {
            // Given
            given(repository.findByOwnerId(OWNER)).willReturn(List.of(
                    project("fini", ProjectStatus.DONE, 500),
                    project("pause", ProjectStatus.PAUSED, 500),
                    project("idée récente", ProjectStatus.IDEA, 1),
                    project("idée ancienne", ProjectStatus.IDEA, 100),
                    project("actif", ProjectStatus.ACTIVE, 1)));

            // When
            var projects = service.list(OWNER);

            // Then
            assertThat(projects).extracting(ProjectResponse::title)
                    .containsExactly("actif", "idée ancienne", "idée récente", "pause", "fini");
        }

        @Test
        @DisplayName("Renvoie sous-tâches, progression et étiquettes")
        void shouldExposeSubtasksProgressAndTags() {
            // Given
            var scope = project("Scope web", ProjectStatus.ACTIVE, 1);
            var first = scope.addSubtask("Design", NOW);
            scope.addSubtask("SSO", NOW);
            scope.changeSubtaskStatus(first.getId(), SubtaskStatus.DONE, NOW);
            given(repository.findByOwnerId(OWNER)).willReturn(List.of(scope));

            // When
            var response = service.list(OWNER).getFirst();

            // Then
            assertThat(response.subtasks()).extracting(s -> s.title()).containsExactly("Design", "SSO");
            assertThat(response.progress().done()).isEqualTo(1);
            assertThat(response.progress().total()).isEqualTo(2);
            assertThat(response.progress().percent()).isEqualTo(50);
            assertThat(response.tags()).containsExactly(new ItemTag("scope", "Scope"));
        }
    }

    @Nested
    @DisplayName("Création")
    class Create {

        @Test
        @DisplayName("Crée une idée par défaut")
        void shouldCreateIdeaByDefault() {
            // When
            var created = service.create(OWNER, new CreateProjectRequest("Garage", null));

            // Then
            assertThat(created.status()).isEqualTo(ProjectStatus.IDEA);
            assertThat(created.createdAt()).isEqualTo(NOW);
            assertThat(created.subtasks()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Modification")
    class Update {

        @Test
        @DisplayName("Applique titre, statut, échéance et sous-tâches")
        void shouldApplyFullState() {
            // Given
            var existing = project("Scope", ProjectStatus.IDEA, 10);
            var design = existing.addSubtask("Design", NOW);
            given(repository.findByIdAndOwnerId(existing.getId(), OWNER)).willReturn(Optional.of(existing));

            // When
            var updated = service.update(OWNER, existing.getId(), new UpdateProjectRequest(
                    "Scope web", ProjectStatus.ACTIVE, LocalDate.parse("2027-01-15"),
                    List.of(new SubtaskPayload(design.getId(), "Design", SubtaskStatus.DONE), 
                            new SubtaskPayload(null, "SSO", SubtaskStatus.ACTIVE))));

            // Then
            assertThat(updated.title()).isEqualTo("Scope web");
            assertThat(updated.status()).isEqualTo(ProjectStatus.ACTIVE);
            assertThat(updated.deadline()).isEqualTo(LocalDate.parse("2027-01-15"));
            assertThat(updated.subtasks()).extracting(s -> s.title(), s -> s.status())
                    .containsExactly(tuple("Design", SubtaskStatus.DONE), tuple("SSO", SubtaskStatus.ACTIVE));
            verify(repository).flush();
        }

        @Test
        @DisplayName("Signale un projet introuvable pour l'utilisateur")
        void shouldRejectUnknownProject() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.update(OWNER, id,
                    new UpdateProjectRequest("a", ProjectStatus.IDEA, null, List.of())))
                    .isInstanceOf(WorkItemNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Logo")
    class Logo {

        private static final String IMAGE = "data:image/png;base64,AAAA";

        @Test
        @DisplayName("Enregistre le logo, le garde après une modification, puis le retire")
        void shouldSetKeepAndRemoveLogo() {
            // Given
            var existing = project("Scope", ProjectStatus.DONE, 10);
            given(repository.findByIdAndOwnerId(existing.getId(), OWNER)).willReturn(Optional.of(existing));

            // When
            var withLogo = service.changeLogo(OWNER, existing.getId(), IMAGE);
            var renamed = service.update(OWNER, existing.getId(),
                    new UpdateProjectRequest("Scope web", ProjectStatus.DONE, null, List.of()));
            var withoutLogo = service.changeLogo(OWNER, existing.getId(), null);

            // Then
            assertThat(withLogo.logo()).isEqualTo(IMAGE);
            assertThat(renamed.logo()).isEqualTo(IMAGE);
            assertThat(withoutLogo.logo()).isNull();
        }

        @Test
        @DisplayName("Refuse de changer le logo du projet d'un autre utilisateur")
        void shouldRejectOthersProject() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.changeLogo(OWNER, id, IMAGE))
                    .isInstanceOf(WorkItemNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Suppression")
    class Delete {

        @Test
        @DisplayName("Ne supprime rien si le projet appartient à un autre utilisateur")
        void shouldNotDeleteOthersProject() {
            // Given
            var id = UUID.randomUUID();
            given(repository.findByIdAndOwnerId(id, OWNER)).willReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> service.delete(OWNER, id)).isInstanceOf(WorkItemNotFoundException.class);
            verify(repository, never()).delete(any(Project.class));
        }
    }
}
