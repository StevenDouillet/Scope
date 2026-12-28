package com.scope.files.internal;

import com.scope.files.StoredFile;
import com.scope.identity.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Envoi et lecture de fichiers. Le rattachement et la suppression passent par le module concerné. */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "Fichiers", description = "Photos et documents de l'utilisateur")
class FileController {

    private final FileService service;
    private final CurrentUser currentUser;

    FileController(FileService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Envoyer un fichier", description = "Image PNG, JPEG ou WebP, ou PDF, de 15 Mo au plus.")
    StoredFile upload(@RequestPart MultipartFile file) throws IOException {
        return service.store(currentUser.id(), file.getOriginalFilename(), file.getBytes());
    }

    @GetMapping("/{id}/content")
    @Operation(summary = "Lire un fichier")
    ResponseEntity<byte[]> content(@PathVariable UUID id) {
        var download = service.read(currentUser.id(), id);
        var disposition = ContentDisposition.attachment()
                .filename(download.file().name(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.file().contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.content());
    }
}
