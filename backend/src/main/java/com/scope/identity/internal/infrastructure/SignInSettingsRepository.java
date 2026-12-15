package com.scope.identity.internal.infrastructure;

import com.scope.identity.internal.domain.SignInSettings;
import org.springframework.data.jpa.repository.JpaRepository;

/** Lecture des réglages de connexion. Interne au module {@code identity}. */
public interface SignInSettingsRepository extends JpaRepository<SignInSettings, Short> {
}
