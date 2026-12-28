package com.scope.files.internal;

import com.scope.files.FileStorage;
import com.scope.files.StoredFile;
import com.scope.files.internal.FileRejectedException.Reason;
import java.time.Clock;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fichiers stockés dans PostgreSQL, avec un espace limité par utilisateur. */
@Service
class FileService implements FileStorage {

    /** Espace par utilisateur : les fichiers sont dans la base, donc dans chaque sauvegarde. */
    static final long QUOTA_BYTES = 500L * 1024 * 1024;

    private final FileRepository files;
    private final FileContentRepository contents;
    private final Clock clock;

    FileService(FileRepository files, FileContentRepository contents, Clock clock) {
        this.files = files;
        this.contents = contents;
        this.clock = clock;
    }

    /**
     * Enregistre un fichier.
     *
     * @param ownerId propriétaire
     * @param name nom d'origine, nettoyé
     * @param content contenu ; son type est déduit de ses premiers octets
     * @return description du fichier enregistré
     * @throws FileRejectedException si le type n'est pas accepté ou si l'espace est plein
     */
    @Transactional
    StoredFile store(UUID ownerId, @Nullable String name, byte[] content) {
        var type = FileType.detect(content).orElseThrow(() -> new FileRejectedException(Reason.UNSUPPORTED_TYPE));
        if (files.usedBytes(ownerId) + content.length > QUOTA_BYTES) {
            throw new FileRejectedException(Reason.QUOTA_EXCEEDED);
        }
        var file = files.saveAndFlush(
                new FileEntity(ownerId, cleanName(name), type.contentType(), content.length, clock.instant()));
        contents.save(new FileContent(file.getId(), content));
        return file.describe();
    }

    /** Description et contenu d'un fichier de l'utilisateur. */
    @Transactional(readOnly = true)
    Download read(UUID ownerId, UUID id) {
        var file = files.findByIdAndOwnerId(id, ownerId).orElseThrow(() -> new FileNotFoundException(id));
        var content = contents.findById(id).orElseThrow(() -> new FileNotFoundException(id));
        return new Download(file.describe(), content.getContent());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, StoredFile> describe(UUID ownerId, Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return files.findByOwnerIdAndIdIn(ownerId, ids).stream()
                .map(FileEntity::describe)
                .collect(Collectors.toMap(StoredFile::id, Function.identity()));
    }

    @Override
    @Transactional
    public void delete(UUID ownerId, Collection<UUID> ids) {
        if (!ids.isEmpty()) {
            files.deleteAll(files.findByOwnerIdAndIdIn(ownerId, ids));
        }
    }

    /** Garde le nom sans chemin ni caractère de contrôle, et limite sa longueur. */
    private static String cleanName(@Nullable String name) {
        var base = name == null ? "" : name.replaceAll(".*[/\\\\]", "").replaceAll("\\p{Cntrl}", "").strip();
        if (base.isEmpty()) {
            return "fichier";
        }
        return base.length() > FileEntity.MAX_NAME_LENGTH
                ? base.substring(base.length() - FileEntity.MAX_NAME_LENGTH)
                : base;
    }

    /**
     * Fichier prêt à être téléchargé.
     *
     * @param file description
     * @param content contenu complet
     */
    record Download(StoredFile file, byte[] content) {
    }
}
