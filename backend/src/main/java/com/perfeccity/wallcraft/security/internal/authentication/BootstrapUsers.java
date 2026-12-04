package com.perfeccity.wallcraft.security.internal.authentication;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class BootstrapUsers implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapUsers.class);

    private final BootstrapUsersProperties properties;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;

    BootstrapUsers(BootstrapUsersProperties properties, AppUserRepository users, PasswordEncoder encoder) {
        this.properties = properties;
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (BootstrapUsersProperties.BootstrapUser u : properties.bootstrapUsers()) {
            String username = u.username().toLowerCase();
            if (!users.existsById(username)) {
                users.save(new AppUser(username, encoder.encode(u.password()), u.displayName(), u.role()));
                log.info("Created bootstrap user '{}' with role {}", username, u.role());
            }
        }
    }
}
