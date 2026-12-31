/**
 * Calendrier : événements de calendriers externes (Google, iCloud, Outlook…), en lecture seule.
 *
 * <p>Chaque source est un lien iCalendar collé par l'utilisateur. Le module ne publie aucun
 * contrat et ne dépend que de {@code identity} et {@code shared}. Voir l'ADR 0013.</p>
 */
@ApplicationModule(displayName = "Calendar")
package com.scope.calendar;

import org.springframework.modulith.ApplicationModule;
