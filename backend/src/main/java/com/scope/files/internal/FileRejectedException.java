package com.scope.files.internal;

/** Fichier refusé à l'envoi. */
class FileRejectedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Motif du refus, traduit par l'interface. */
    enum Reason {
        /** Ni image PNG, JPEG ou WebP, ni PDF. */
        UNSUPPORTED_TYPE,
        /** L'espace de l'utilisateur est plein. */
        QUOTA_EXCEEDED
    }

    private final Reason reason;

    FileRejectedException(Reason reason) {
        super("Fichier refusé : " + reason);
        this.reason = reason;
    }

    Reason getReason() {
        return reason;
    }
}
