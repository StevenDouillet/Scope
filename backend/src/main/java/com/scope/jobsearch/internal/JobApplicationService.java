package com.scope.jobsearch.internal;

import com.scope.jobsearch.internal.JobApplicationDtos.CreateJobApplicationRequest;
import com.scope.jobsearch.internal.JobApplicationDtos.JobApplicationResponse;
import com.scope.jobsearch.internal.JobApplicationDtos.UpdateJobApplicationRequest;
import com.scope.workitems.WorkItemNotFoundException;
import com.scope.workitems.WorkItemType;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cas d'usage de la page Recherche d'emploi. Toutes les opérations portent sur
 * les candidatures de l'utilisateur connecté : une candidature d'autrui est
 * « introuvable ».
 */
@Service
class JobApplicationService {

    /** Offres, entretiens, postulées, à postuler, refusées (ordre de {@code sortJobs}). */
    private static final List<JobApplicationStatus> STATUS_ORDER = List.of(JobApplicationStatus.OFFER,
            JobApplicationStatus.INTERVIEW, JobApplicationStatus.APPLIED, JobApplicationStatus.WISHLIST,
            JobApplicationStatus.REJECTED);

    private final JobApplicationRepository applications;
    private final Clock clock;

    JobApplicationService(JobApplicationRepository applications, Clock clock) {
        this.applications = applications;
        this.clock = clock;
    }

    /** Étape, puis ordre choisi ; les cartes pas encore placées : relances, puis dernier mouvement. */
    static Comparator<JobApplication> displayOrder(Instant now) {
        return Comparator
                .comparingInt((JobApplication job) -> STATUS_ORDER.indexOf(job.getStatus()))
                .thenComparingInt(JobApplication::getPosition)
                .thenComparing((JobApplication job) -> job.needsFollowUp(now), Comparator.reverseOrder())
                .thenComparing(JobApplication::getLastActivityAt, Comparator.reverseOrder());
    }

    /** Candidatures de l'utilisateur dans l'ordre d'affichage. */
    @Transactional(readOnly = true)
    List<JobApplicationResponse> list(UUID ownerId) {
        return applications.findByOwnerId(ownerId).stream()
                .sorted(displayOrder(clock.instant()))
                .map(JobApplicationService::toResponse)
                .toList();
    }

    @Transactional
    JobApplicationResponse create(UUID ownerId, CreateJobApplicationRequest request) {
        var status = request.status() != null ? request.status() : JobApplicationStatus.APPLIED;
        var job = JobApplication.create(ownerId, request.company(), Objects.requireNonNullElse(request.role(), ""),
                Objects.requireNonNullElse(request.url(), ""), status, clock.instant());
        return toResponse(applications.save(job));
    }

    /**
     * Applique l'état envoyé par la carte ou la fenêtre d'édition. Seul un
     * changement d'étape compte comme un mouvement (date de candidature, relance).
     */
    @Transactional
    JobApplicationResponse update(UUID ownerId, UUID id, UpdateJobApplicationRequest request) {
        var job = load(ownerId, id);
        var now = clock.instant();
        job.edit(request.company(), request.role(), request.url(), request.notes(), now);
        job.changeDeadline(request.deadline(), now);
        if (job.getStatus() != request.status()) {
            job.moveTo(request.status(), now);
        }
        applications.flush();
        return toResponse(job);
    }

    /** « J'ai relancé » : remet à zéro le délai avant la prochaine relance. */
    @Transactional
    JobApplicationResponse recordFollowUp(UUID ownerId, UUID id) {
        var job = load(ownerId, id);
        job.recordFollowUp(clock.instant());
        applications.flush();
        return toResponse(job);
    }

    @Transactional
    void delete(UUID ownerId, UUID id) {
        applications.delete(load(ownerId, id));
    }

    private JobApplication load(UUID ownerId, UUID id) {
        return applications.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new WorkItemNotFoundException(WorkItemType.JOB_APPLICATION, id));
    }

    private static JobApplicationResponse toResponse(JobApplication job) {
        return new JobApplicationResponse(job.getId(), job.getCompany(), job.getRole(), job.getUrl(), job.getNotes(),
                job.getStatus(), job.getAppliedAt().orElse(null), job.getLastActivityAt(),
                job.getDeadline().orElse(null), job.isClosed(), job.getPosition(), job.getCreatedAt(), job.getUpdatedAt());
    }
}
