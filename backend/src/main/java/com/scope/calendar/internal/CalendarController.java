package com.scope.calendar.internal;

import com.scope.calendar.internal.CalendarDtos.NewSource;
import com.scope.calendar.internal.CalendarDtos.SourceChanges;
import com.scope.calendar.internal.CalendarDtos.SourceView;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API de la page Calendrier. */
@RestController
@RequestMapping("/api/v1/calendar")
@Tag(name = "Calendrier", description = "Événements de calendriers externes, en lecture seule")
class CalendarController {

    private final CalendarService service;
    private final CurrentUser currentUser;

    CalendarController(CalendarService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping("/events")
    @Operation(summary = "Lire les événements d'une période",
            description = "Calendriers affichés seulement, triés ; bornes incluses, dans le fuseau donné.")
    List<CalendarEvent> events(@RequestParam LocalDate from, @RequestParam LocalDate to,
            @RequestParam ZoneId zone) {
        return service.events(currentUser.id(), from, to, zone);
    }

    @GetMapping("/sources")
    @Operation(summary = "Lister mes calendriers", description = "Leur lien, secret, n'est jamais renvoyé.")
    List<SourceView> sources() {
        return service.sources(currentUser.id());
    }

    @PostMapping("/sources")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Suivre un calendrier", description = "Lien iCal en https:// ou webcal://, lu aussitôt.")
    SourceView add(@Valid @RequestBody NewSource draft) {
        return service.add(currentUser.id(), draft);
    }

    @PutMapping("/sources/{id}")
    @Operation(summary = "Changer le nom, la couleur ou l'affichage d'un calendrier")
    SourceView change(@PathVariable UUID id, @Valid @RequestBody SourceChanges changes) {
        return service.change(currentUser.id(), id, changes);
    }

    @DeleteMapping("/sources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Ne plus suivre un calendrier", description = "Le calendrier d'origine n'est pas touché.")
    void remove(@PathVariable UUID id) {
        service.remove(currentUser.id(), id);
    }

    @PostMapping("/sync")
    @Operation(summary = "Relire les calendriers",
            description = "Seulement ceux qui datent de plus de 15 minutes, ou de 30 secondes si `force` est vrai.")
    List<SourceView> sync(@RequestParam(defaultValue = "false") boolean force) {
        return service.sync(currentUser.id(), force);
    }
}
