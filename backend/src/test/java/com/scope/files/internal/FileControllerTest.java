package com.scope.files.internal;

import com.scope.identity.internal.security.JwtCurrentUserTestConfiguration;
import com.scope.identity.internal.security.SecurityTestConfiguration;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@WebMvcTest(FileController.class)
@Import({SecurityTestConfiguration.class, JwtCurrentUserTestConfiguration.class, FileService.class,
    FileControllerTest.FixedClock.class})
@DisplayName("API des fichiers")
class FileControllerTest {

    private static final UUID USER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");
    private static final byte[] PDF = "%PDF-1.7 contenu".getBytes(StandardCharsets.US_ASCII);

    @TestConfiguration
    static class FixedClock {

        @Bean
        Clock clock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private FileRepository files;
    @MockitoBean
    private FileContentRepository contents;

    @BeforeEach
    void setUp() {
        given(files.saveAndFlush(any(FileEntity.class))).willAnswer(invocation -> invocation.getArgument(0));
    }

    private static RequestPostProcessor user() {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(j -> j.subject(USER.toString()));
    }

    private MvcTestResult upload(String name, String announcedType, byte[] content) {
        return mvc.post().uri("/api/v1/files").multipart()
                .file(new MockMultipartFile("file", name, announcedType, content)).with(user()).exchange();
    }

    @Nested
    @DisplayName("Envoi")
    class Upload {

        @Test
        @DisplayName("Reconnaît le type au contenu et nettoie le nom")
        void shouldDetectTypeFromContent() {
            var result = upload("C:\\docs\\carte grise.pdf", "image/png", PDF);

            assertThat(result).hasStatus(201).bodyJson().extractingPath("$.contentType").isEqualTo("application/pdf");
            assertThat(result).bodyJson().extractingPath("$.name").isEqualTo("carte grise.pdf");
        }

        @Test
        @DisplayName("Refuse un contenu actif déguisé en image")
        void shouldRejectOtherTypes() {
            var svg = "<svg onload=alert(1)>".getBytes(StandardCharsets.US_ASCII);

            assertThat(upload("photo.png", "image/png", svg)).hasStatus4xxClientError();
            verify(contents, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Lecture")
    class Read {

        @Test
        @DisplayName("Renvoie le contenu à son propriétaire")
        void shouldReturnContent() {
            var file = new FileEntity(USER, "facture été.pdf", "application/pdf", PDF.length, NOW);
            given(files.findByIdAndOwnerId(file.getId(), USER)).willReturn(Optional.of(file));
            given(contents.findById(file.getId())).willReturn(Optional.of(new FileContent(file.getId(), PDF)));

            var result = mvc.get().uri("/api/v1/files/{id}/content", file.getId()).with(user()).exchange();

            assertThat(result).hasStatusOk().hasContentType("application/pdf")
                    .hasHeader("X-Content-Type-Options", "nosniff");
            assertThat(result).body().isEqualTo(PDF);
        }

        @Test
        @DisplayName("Répond 404 pour le fichier d'un autre utilisateur")
        void shouldHideForeignFile() {
            var id = UUID.randomUUID();
            given(files.findByIdAndOwnerId(id, USER)).willReturn(Optional.empty());

            assertThat(mvc.get().uri("/api/v1/files/{id}/content", id).with(user()).exchange()).hasStatus(404);
            verify(contents, never()).findById(id);
        }
    }
}
