package com.scope.modules.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import com.scope.modules.AppModule;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

@WebMvcTest(ModuleController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class})
@DisplayName("API des modules")
class ModuleControllerTest {

    private static final UUID USER = UUID.randomUUID();

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ModuleService service;

    private MvcTestResult put(String module, String json) {
        return mvc.put().uri("/api/v1/modules/{module}", module)
                .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString())))
                .contentType(MediaType.APPLICATION_JSON).content(json).exchange();
    }

    @Nested
    @DisplayName("Changement d'état")
    class Change {

        @Test
        @DisplayName("Enregistre le choix et renvoie tous les états")
        void shouldChangeModule() {
            given(service.change(USER, AppModule.GARAGE, false))
                    .willReturn(List.of(new ModuleState(AppModule.GARAGE, false)));

            assertThat(put("GARAGE", "{\"enabled\":false}")).hasStatusOk().bodyJson()
                    .extractingPath("$[0].enabled").isEqualTo(false);
        }

        @Test
        @DisplayName("Refuse un module inconnu ou un état absent")
        void shouldRejectInvalidRequest() {
            assertThat(put("SETTINGS", "{\"enabled\":false}")).hasStatus(400);
            assertThat(put("GARAGE", "{}")).hasStatus(400);
            verifyNoInteractions(service);
        }

        @Test
        @DisplayName("Répond 401 sans jeton")
        void shouldRequireToken() {
            assertThat(mvc.get().uri("/api/v1/modules").exchange()).hasStatus(401);
        }
    }
}
