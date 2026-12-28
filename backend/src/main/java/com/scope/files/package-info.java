/**
 * Stockage de fichiers (images et PDF) des utilisateurs, réutilisable par tous les modules.
 *
 * <p>Contrat public : {@link com.scope.files.FileStorage}. Un module garde les identifiants
 * de ses fichiers et les supprime quand il n'en a plus besoin. Les contenus sont en base, donc
 * inclus dans les sauvegardes (ADR 0012).</p>
 */
@ApplicationModule(displayName = "Files")
package com.scope.files;

import org.springframework.modulith.ApplicationModule;
