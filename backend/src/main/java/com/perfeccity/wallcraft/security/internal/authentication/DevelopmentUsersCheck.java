package com.perfeccity.wallcraft.security.internal.authentication;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Refuses to start outside the {@code dev} profile when the database still holds a development user with its public
 * password, for example because a development database was reused. Runs before the web server accepts requests and
 * changes nothing in the database.
 */
@Component
@Profile("!dev")
class DevelopmentUsersCheck implements SmartInitializingSingleton {

    /** Users of {@code application-dev.yml}; each one's password equals its username. */
    private static final List<String> DEVELOPMENT_USERS = List.of("admin", "designer", "consultant");

    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    DevelopmentUsersCheck(AppUserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void afterSingletonsInstantiated() {
        List<String> unsafe = users.findAllById(DEVELOPMENT_USERS).stream()
                .filter(AppUser::isEnabled)
                .filter(u -> encoder.matches(u.getUsername(), u.getPasswordHash()))
                .map(AppUser::getUsername).sorted().toList();
        if (!unsafe.isEmpty()) {
            throw new IllegalStateException("WallCraft OS did not start: this database contains development users with "
                    + "public passwords: " + String.join(", ", unsafe) + ". Use a database that was never started with "
                    + "the 'dev' profile, or disable these users first.");
        }
    }
}
