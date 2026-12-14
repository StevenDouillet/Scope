package com.scope.identity.internal.application;

import com.scope.identity.NewUserInitializer;
import com.scope.identity.internal.domain.User;
import com.scope.identity.internal.infrastructure.UserRepository;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Enregistre un nouvel utilisateur et prépare ses données de départ
 * ({@link NewUserInitializer}), dans la transaction de l'appelant.
 */
@Component
public class UserRegistration {

    private final UserRepository users;
    private final List<NewUserInitializer> initializers;

    public UserRegistration(UserRepository users, List<NewUserInitializer> initializers) {
        this.users = users;
        this.initializers = List.copyOf(initializers);
    }

    /**
     * @param user utilisateur créé, non encore persisté
     * @return utilisateur enregistré
     */
    public User register(User user) {
        var saved = users.save(user);
        initializers.forEach(initializer -> initializer.initialize(saved.getId()));
        return saved;
    }
}
