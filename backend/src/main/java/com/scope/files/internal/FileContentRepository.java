package com.scope.files.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Contenus des fichiers ; le propriétaire est vérifié sur leur description. */
interface FileContentRepository extends JpaRepository<FileContent, UUID> {
}
