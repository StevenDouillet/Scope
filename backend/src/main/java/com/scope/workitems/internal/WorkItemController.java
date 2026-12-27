package com.scope.workitems.internal;

import com.scope.identity.CurrentUser;
import com.scope.workitems.TagCount;
import com.scope.workitems.TagIndexService;
import com.scope.workitems.UpcomingDeadline;
import com.scope.workitems.UpcomingDeadlineService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Vues transverses aux tâches, projets et candidatures. */
@RestController
@RequestMapping("/api/v1/work-items")
@Tag(name = "Éléments de travail", description = "Vues communes aux tâches, projets et candidatures")
class WorkItemController {

    private final UpcomingDeadlineService deadlines;
    private final TagIndexService tags;
    private final WorkItemStatsService stats;
    private final WorkItemHandlerRegistry handlers;
    private final CurrentUser currentUser;
    private final Clock clock;

    WorkItemController(UpcomingDeadlineService deadlines, TagIndexService tags, WorkItemStatsService stats,
            WorkItemHandlerRegistry handlers, CurrentUser currentUser, Clock clock) {
        this.deadlines = deadlines;
        this.tags = tags;
        this.stats = stats;
        this.handlers = handlers;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @GetMapping("/deadlines")
    @Operation(summary = "Deadlines du mois",
            description = "Éléments non clos dont l'échéance tombe dans les 31 prochains jours, retards en tête.")
    List<UpcomingDeadline> upcomingDeadlines(
            @Parameter(description = "Date du jour de l'utilisateur (AAAA-MM-JJ). Par défaut : date UTC du serveur.")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate today) {
        var reference = today != null ? today : LocalDate.now(clock);
        return deadlines.upcoming(currentUser.id(), reference, UpcomingDeadlineService.DEFAULT_WINDOW_DAYS);
    }

    @GetMapping("/stats")
    @Operation(summary = "Statistiques",
            description = "Par type : nombre d'éléments, éléments ouverts et décompte par statut (indicateurs de la vue d'ensemble).")
    List<WorkItemStats> stats() {
        return stats.statsOf(currentUser.id());
    }

    @GetMapping("/tags")
    @Operation(summary = "Étiquettes",
            description = "Étiquettes automatiques des tâches et projets, des plus fréquentes aux plus rares.")
    List<TagCount> tags() {
        return tags.countTags(currentUser.id());
    }

    @PutMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Ordonner une colonne de kanban",
            description = "Range les cartes d'une colonne dans l'ordre envoyé. Un identifiant inconnu est ignoré.")
    void reorder(@Valid @RequestBody ReorderRequest request) {
        handlers.handlerFor(request.type()).reorder(currentUser.id(), request.ids());
    }
}
