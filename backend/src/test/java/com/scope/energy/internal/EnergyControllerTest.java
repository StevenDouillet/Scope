package com.scope.energy.internal;

import com.scope.energy.internal.EnergyDtos.MeterView;
import com.scope.energy.internal.EnergyDtos.Status;
import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import java.time.Instant;
import java.time.LocalDate;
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
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(EnergyController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API de l'énergie")
class EnergyControllerTest {

    private static final UUID USER = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private EnergyService service;

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private MvcTestResult put(String path, String json) {
        return mvc.put().uri("/api/v1/energy" + path).with(user())
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    @Nested
    @DisplayName("Compteur")
    class Meter {

        @Test
        @DisplayName("Relie un compteur sans jamais renvoyer son jeton")
        void shouldConnect() {
            given(service.connect(USER, "a.b.c")).willReturn(new Status(
                    new MeterView("1111", Instant.EPOCH, null, null, null, null, null)));

            assertThat(put("/meter", "{\"token\":\"a.b.c\"}")).hasStatusOk().bodyText()
                    .contains("\"pointId\":\"1111\"").doesNotContain("a.b.c");
        }

        @Test
        @DisplayName("Explique un jeton refusé et refuse un jeton vide")
        void shouldExplainRefusal() {
            given(service.connect(any(), any())).willThrow(new EnergyException(EnergyFailure.INVALID_TOKEN));

            assertThat(put("/meter", "{\"token\":\"x\"}")).hasStatus(422).bodyJson().extractingPath("$.detail")
                    .isEqualTo(EnergyFailure.INVALID_TOKEN.message());
            assertThat(put("/meter", "{\"token\":\" \"}")).hasStatus(400);
        }

        @Test
        @DisplayName("Répond 401 sans jeton de session")
        void shouldRequireSession() {
            assertThat(mvc.get().uri("/api/v1/energy/meter").exchange()).hasStatus(401);
            assertThat(mvc.post().uri("/api/v1/energy/sync").exchange()).hasStatus(401);
            verifyNoInteractions(service);
        }
    }

    @Nested
    @DisplayName("Tarif et rapport")
    class TariffAndReport {

        @Test
        @DisplayName("Refuse un tarif négatif ou incomplet")
        void shouldValidateTariff() {
            assertThat(put("/tariff", "{\"price\":-1,\"offPeakRanges\":[],\"monthlyFee\":10}")).hasStatus(400);
            assertThat(put("/tariff", "{\"offPeakRanges\":[],\"monthlyFee\":10}")).hasStatus(400);
            assertThat(put("/tariff", """
                    {"price":0.2,"offPeakPrice":0.1,"offPeakRanges":[{"start":"22:00"}],"monthlyFee":10}"""))
                    .hasStatus(400);
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("Lit la période demandée, et 404 sans compteur")
        void shouldReadReport() {
            given(service.report(USER, Period.WEEK, null)).willThrow(new MeterNotFoundException());

            assertThat(mvc.get().uri("/api/v1/energy/report?period=MONTH&date=2026-12-30").with(user()).exchange())
                    .hasStatusOk();
            verify(service).report(USER, Period.MONTH, LocalDate.parse("2026-12-30"));
            assertThat(mvc.get().uri("/api/v1/energy/report?period=WEEK").with(user()).exchange()).hasStatus(404);
            assertThat(mvc.get().uri("/api/v1/energy/report?period=CENTURY").with(user()).exchange()).hasStatus(400);
        }
    }
}
