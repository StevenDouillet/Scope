package com.scope.calendar.internal;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Lecture d'un calendrier iCalendar")
class FeedReaderTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private final FeedReader reader = new FeedReader();

    private List<CalendarEvent> read(String from, String to, String... lines) {
        return read(PARIS, from, to, lines);
    }

    private List<CalendarEvent> read(ZoneId zone, String from, String to, String... lines) {
        var content = "BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:test\r\n" + String.join("\r\n", lines)
                + "\r\nEND:VCALENDAR\r\n";
        return reader.read(UUID.randomUUID(), content, LocalDate.parse(from), LocalDate.parse(to), zone).stream()
                .sorted(CalendarEvent.BY_START).toList();
    }

    private static List<String> days(List<CalendarEvent> events) {
        return events.stream().map(event -> event.firstDay().toString()).toList();
    }

    @Nested
    @DisplayName("Événement unique")
    class Single {

        @Test
        @DisplayName("Garde l'instant et donne le jour dans le fuseau de l'utilisateur")
        void shouldConvertToUserZone() {
            var events = read("2027-01-11", "2027-01-11", "BEGIN:VEVENT", "UID:a", "SUMMARY:Dentiste",
                    "LOCATION:Lyon", "DTSTART:20270110T233000Z", "DTEND:20270111T003000Z", "END:VEVENT");

            assertThat(events).singleElement().satisfies(event -> {
                assertThat(event.title()).isEqualTo("Dentiste");
                assertThat(event.location()).isEqualTo("Lyon");
                assertThat(event.startsAt()).isEqualTo(Instant.parse("2027-01-10T23:30:00Z"));
                assertThat(event.firstDay()).isEqualTo("2027-01-11");
                assertThat(event.lastDay()).isEqualTo("2027-01-11");
            });
        }

        @Test
        @DisplayName("Lit une heure sans fuseau dans celui de l'utilisateur, où qu'il soit")
        void shouldReadFloatingTime() {
            String[] lines = {"BEGIN:VEVENT", "UID:a", "DTSTART:20270111T090000", "DURATION:PT1H", "END:VEVENT"};

            assertThat(read("2027-01-11", "2027-01-11", lines)).singleElement()
                    .satisfies(event -> assertThat(event.startsAt()).isEqualTo("2027-01-11T08:00:00Z"));
            assertThat(read(ZoneId.of("America/New_York"), "2027-01-11", "2027-01-11", lines)).singleElement()
                    .satisfies(event -> assertThat(event.endsAt()).isEqualTo("2027-01-11T15:00:00Z"));
        }

        @Test
        @DisplayName("Une journée entière reste au même jour et sa fin est exclue")
        void shouldReadAllDay() {
            for (var zone : List.of(PARIS, ZoneId.of("America/New_York"), ZoneId.of("Asia/Tokyo"))) {
                var events = read(zone, "2027-03-01", "2027-03-31", "BEGIN:VEVENT", "UID:a", "SUMMARY:Vacances",
                        "DTSTART;VALUE=DATE:20270326", "DTEND;VALUE=DATE:20270330", "END:VEVENT");

                assertThat(events).singleElement().satisfies(event -> {
                    assertThat(event.allDay()).isTrue();
                    assertThat(event.startsAt()).isNull();
                    assertThat(event.firstDay()).isEqualTo("2027-03-26");
                    assertThat(event.lastDay()).isEqualTo("2027-03-29");
                });
            }
        }

        @Test
        @DisplayName("Un événement qui finit à minuit n'occupe pas le lendemain")
        void shouldEndBeforeMidnight() {
            assertThat(read("2027-01-12", "2027-01-12", "BEGIN:VEVENT", "UID:a", "DTSTART:20270111T200000",
                    "DTEND:20270112T000000", "END:VEVENT")).isEmpty();
        }

        @Test
        @DisplayName("Ignore un événement annulé et retire le HTML des notes")
        void shouldCleanUp() {
            var events = read("2027-01-11", "2027-01-11",
                    "BEGIN:VEVENT", "UID:a", "STATUS:CANCELLED", "DTSTART:20270111T090000", "END:VEVENT",
                    "BEGIN:VEVENT", "UID:b", "DTSTART:20270111T090000",
                    "DESCRIPTION:<b>Salle</b> 3<br>Tom &amp\\; Léa", "END:VEVENT");

            assertThat(events).singleElement()
                    .satisfies(event -> assertThat(event.description()).isEqualTo("Salle 3\nTom & Léa"));
        }
    }

    @Nested
    @DisplayName("Répétition")
    class Repeated {

        @Test
        @DisplayName("Garde l'heure locale au passage à l'heure d'été")
        void shouldKeepLocalTimeAcrossDst() {
            var events = read("2027-03-25", "2027-04-05", "BEGIN:VEVENT", "UID:a",
                    "DTSTART;TZID=Europe/Paris:20200106T090000", "DTEND;TZID=Europe/Paris:20200106T100000",
                    "RRULE:FREQ=WEEKLY;BYDAY=MO", "END:VEVENT");

            assertThat(events).extracting(CalendarEvent::startsAt).containsExactly(
                    Instant.parse("2027-03-29T07:00:00Z"), Instant.parse("2027-04-05T07:00:00Z"));
            assertThat(read("2027-03-22", "2027-03-22", "BEGIN:VEVENT", "UID:a",
                    "DTSTART;TZID=Europe/Paris:20200106T090000", "RRULE:FREQ=WEEKLY;BYDAY=MO", "END:VEVENT"))
                    .extracting(CalendarEvent::startsAt).containsExactly(Instant.parse("2027-03-22T08:00:00Z"));
        }

        @Test
        @DisplayName("Répète une journée entière au bon jour, dans tous les fuseaux")
        void shouldRepeatAllDay() {
            for (var zone : List.of(PARIS, ZoneId.of("America/New_York"), ZoneId.of("Asia/Tokyo"))) {
                assertThat(days(read(zone, "2027-01-01", "2029-12-31", "BEGIN:VEVENT", "UID:a",
                        "DTSTART;VALUE=DATE:19900715", "RRULE:FREQ=YEARLY", "END:VEVENT")))
                        .containsExactly("2027-07-15", "2028-07-15", "2029-07-15");
            }
        }

        @Test
        @DisplayName("Retire les exceptions et remplace les occurrences déplacées ou annulées")
        void shouldApplyExceptions() {
            var events = read("2027-01-01", "2027-01-31",
                    "BEGIN:VEVENT", "UID:a", "SUMMARY:Sport", "DTSTART;TZID=Europe/Paris:20270104T180000",
                    "RRULE:FREQ=WEEKLY", "EXDATE;TZID=Europe/Paris:20270111T180000", "END:VEVENT",
                    "BEGIN:VEVENT", "UID:a", "SUMMARY:Sport déplacé",
                    "RECURRENCE-ID;TZID=Europe/Paris:20270118T180000",
                    "DTSTART;TZID=Europe/Paris:20270119T200000", "END:VEVENT",
                    "BEGIN:VEVENT", "UID:a", "STATUS:CANCELLED", "RECURRENCE-ID;TZID=Europe/Paris:20270125T180000",
                    "DTSTART;TZID=Europe/Paris:20270125T180000", "END:VEVENT");

            assertThat(events).extracting(CalendarEvent::title).containsExactly("Sport", "Sport déplacé");
            assertThat(days(events)).containsExactly("2027-01-04", "2027-01-19");
        }

        @Test
        @DisplayName("Retire une exception d'une journée entière")
        void shouldExcludeAllDay() {
            assertThat(days(read("2027-01-04", "2027-01-07", "BEGIN:VEVENT", "UID:a",
                    "DTSTART;VALUE=DATE:20270104", "RRULE:FREQ=DAILY;COUNT=3", "EXDATE;VALUE=DATE:20270105",
                    "END:VEVENT"))).containsExactly("2027-01-04", "2027-01-06");
        }

        @Test
        @DisplayName("Trouve l'occurrence longue commencée avant la période")
        void shouldFindOngoingOccurrence() {
            assertThat(days(read("2027-01-14", "2027-01-14", "BEGIN:VEVENT", "UID:a",
                    "DTSTART;VALUE=DATE:20260105", "DTEND;VALUE=DATE:20260110", "RRULE:FREQ=WEEKLY", "END:VEVENT")))
                    .containsExactly("2027-01-11");
        }

        @Test
        @DisplayName("Ne calcule pas une répétition à la seconde")
        void shouldIgnoreExtremeFrequency() {
            assertThat(read("2027-01-14", "2027-01-14", "BEGIN:VEVENT", "UID:a", "DTSTART:19700101T000000Z",
                    "RRULE:FREQ=SECONDLY", "END:VEVENT")).isEmpty();
        }
    }
}
