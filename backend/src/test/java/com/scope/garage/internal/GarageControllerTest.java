package com.scope.garage.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest({GarageController.class, VehicleController.class, MaintenanceController.class, DocumentController.class,
    UpgradeController.class, ExpenseController.class})
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API du garage")
class GarageControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final UUID ID = UUID.randomUUID();
    private static final String TODAY = "2026-12-14";

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private GarageSummaryService summary;
    @MockitoBean
    private VehicleService vehicles;
    @MockitoBean
    private HistoryService history;
    @MockitoBean
    private MaintenanceService maintenance;
    @MockitoBean
    private DocumentService documents;
    @MockitoBean
    private UpgradeService upgrades;
    @MockitoBean
    private ExpenseService expenses;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private MvcTestResult post(String uri, String json) {
        return mvc.post().uri("/api/v1/garage" + uri).with(user()).contentType(MediaType.APPLICATION_JSON)
                .content(json).exchange();
    }

    private MvcTestResult put(String uri, String json) {
        return mvc.put().uri("/api/v1/garage" + uri).with(user()).contentType(MediaType.APPLICATION_JSON)
                .content(json).exchange();
    }

    @Nested
    @DisplayName("Vues du garage")
    class Views {

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/garage/alerts?today=" + TODAY).exchange()).hasStatus(401);
        }

        @Test
        @DisplayName("Une voiture de circuit n'a par défaut aucun suivi administratif")
        void shouldListUsages() {
            var result = mvc.get().uri("/api/v1/garage/usages").with(user()).exchange();

            assertThat(result).hasStatusOk().bodyJson()
                    .extractingPath("$[?(@.usage == 'TRACK')].features[*]").asArray()
                    .isNotEmpty().doesNotContain("INSURANCE", "INSPECTION", "REGISTRATION", "MILEAGE");
        }

        @Test
        @DisplayName("Transmet la date du jour et les filtres des dépenses")
        void shouldForwardFilters() {
            var day = LocalDate.parse(TODAY);

            assertThat(mvc.get().uri("/api/v1/garage/vehicles?today={d}", TODAY)
                    .with(user()).exchange()).hasStatusOk();
            assertThat(mvc.get().uri("/api/v1/garage/vehicles/{id}/expenses?today={d}&category=REPAIR&from=2026-01-01",
                    ID, TODAY).with(user()).exchange()).hasStatusOk();

            verify(vehicles).list(USER, day);
            verify(expenses).report(USER, ID, new ExpenseService.Filter(ExpenseCategory.REPAIR,
                    LocalDate.parse("2026-01-01"), null), day);
        }
    }

    @Nested
    @DisplayName("Véhicules")
    class Vehicles {

        @Test
        @DisplayName("Crée avec la marque, le modèle et l'usage seulement")
        void shouldCreateWithMinimum() {
            given(vehicles.create(eq(USER), any(), eq(LocalDate.parse(TODAY)))).willReturn(ID);

            var result = post("/vehicles?today=" + TODAY,
                    "{\"identity\":{\"make\":\"BMW\",\"model\":\"M2\"},\"usage\":\"ROAD\"}");

            assertThat(result).hasStatus(201).bodyJson().extractingPath("$.id").isEqualTo(ID.toString());
        }

        @Test
        @DisplayName("Refuse une marque vide ou un kilométrage négatif")
        void shouldValidate() {
            var result = post("/vehicles?today=" + TODAY,
                    "{\"identity\":{\"make\":\" \",\"model\":\"M2\"},\"usage\":\"ROAD\",\"mileageKm\":-1}");

            assertThat(result).hasStatus(400);
            assertThat(result).bodyText().contains("identity.make", "mileageKm");
            verifyNoInteractions(vehicles);
        }

        @Test
        @DisplayName("Répond 404 pour un véhicule inconnu ou d'un autre utilisateur")
        void shouldReturnNotFound() {
            willThrow(new GarageItemNotFoundException(ID)).given(vehicles).delete(USER, ID);

            assertThat(mvc.delete().uri("/api/v1/garage/vehicles/{id}", ID).with(user()).exchange()).hasStatus(404)
                    .bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:garage-item-not-found");
        }

        @Test
        @DisplayName("Transmet relevé, photo et archivage")
        void shouldForwardUpdates() {
            assertThat(put("/vehicles/" + ID + "/mileage", "{\"readOn\":\"2026-12-14\",\"mileageKm\":100}"))
                    .hasStatus(204);
            assertThat(put("/vehicles/" + ID + "/photo", "{\"fileId\":\"" + ID + "\"}")).hasStatus(204);
            assertThat(put("/vehicles/" + ID + "/archived", "{\"archived\":true}")).hasStatus(204);

            verify(vehicles).updateMileage(USER, ID, 100, LocalDate.parse(TODAY));
            verify(vehicles).setPhoto(USER, ID, ID);
            verify(vehicles).setArchived(USER, ID, true);
        }
    }

    @Nested
    @DisplayName("Entretiens et échéances")
    class Maintenance {

        @Test
        @DisplayName("Enregistre un entretien lié à une échéance")
        void shouldCreateFromSchedule() {
            var schedule = UUID.randomUUID();
            given(maintenance.create(eq(USER), eq(ID), eq(schedule), any())).willReturn(ID);

            assertThat(post("/vehicles/" + ID + "/maintenance?scheduleId=" + schedule,
                    "{\"type\":\"ENGINE_OIL\",\"doneOn\":\"2026-12-14\",\"selfMade\":true}")).hasStatus(201);
        }

        @Test
        @DisplayName("Répond 400 pour une échéance sans critère")
        void shouldRejectEmptySchedule() {
            given(maintenance.createSchedule(any(), any(), any())).willThrow(new IllegalArgumentException("vide"));

            assertThat(post("/vehicles/" + ID + "/schedules", "{\"type\":\"SERVICE\"}")).hasStatus(400)
                    .bodyJson().extractingPath("$.type").isEqualTo("urn:scope:problem:garage-invalid-item");
        }

        @Test
        @DisplayName("Reporte, désactive et termine une échéance")
        void shouldForwardScheduleActions() {
            assertThat(put("/schedules/" + ID + "/snoozed", "{\"until\":\"2026-12-21\"}")).hasStatus(204);
            assertThat(put("/schedules/" + ID + "/active", "{\"active\":false}")).hasStatus(204);
            assertThat(post("/schedules/" + ID + "/completions", "{\"doneOn\":\"2026-12-14\"}")).hasStatus(204);
            assertThat(put("/documents/" + ID + "/snoozed", "{}")).hasStatus(204);

            verify(maintenance).snoozeSchedule(USER, ID, LocalDate.parse("2026-12-21"));
            verify(maintenance).setScheduleActive(USER, ID, false);
            verify(maintenance).completeSchedule(USER, ID, LocalDate.parse(TODAY));
            verify(documents).snooze(USER, ID, null);
        }
    }

    @Nested
    @DisplayName("Améliorations et dépenses")
    class UpgradesAndExpenses {

        @Test
        @DisplayName("Refuse un lien produit qui n'est pas http(s)")
        void shouldRejectUnsafeUrl() {
            assertThat(post("/vehicles/" + ID + "/upgrades",
                    "{\"title\":\"x\",\"status\":\"IDEA\",\"productUrl\":\"javascript://alert(1)\"}")).hasStatus(400);
            verifyNoInteractions(upgrades);
        }

        @Test
        @DisplayName("Range et déplace les cartes du kanban")
        void shouldForwardBoardMoves() {
            assertThat(put("/upgrades/order", "{\"ids\":[\"" + ID + "\"]}")).hasStatus(204);
            assertThat(put("/upgrades/" + ID + "/status", "{\"status\":\"ORDERED\"}")).hasStatus(204);

            verify(upgrades).reorder(USER, List.of(ID));
            verify(upgrades).changeStatus(USER, ID, UpgradeStatus.ORDERED);
        }

        @Test
        @DisplayName("Refuse une dépense négative ou sans date")
        void shouldValidateExpense() {
            assertThat(post("/vehicles/" + ID + "/expenses", "{\"category\":\"OTHER\",\"title\":\"x\",\"amount\":-5}"))
                    .hasStatus(400);
            verifyNoInteractions(expenses);
        }
    }
}
