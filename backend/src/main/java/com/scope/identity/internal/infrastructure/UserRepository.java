package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.domain.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Accès aux utilisateurs. Interne au module {@code identity}. */
public interface UserRepository extends JpaRepository<User, UUID> {

    /**
     * @param googleSubject identifiant stable du compte Google
     * @return l'utilisateur rattaché à ce compte, s'il existe
     */
    Optional<User> findByGoogleSubject(String googleSubject);

    /**
     * @param email adresse déjà normalisée ({@link User#normalizeEmail})
     * @return l'utilisateur qui porte cette adresse, s'il existe
     */
    Optional<User> findByEmail(String email);
}
