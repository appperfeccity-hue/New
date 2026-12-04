package com.perfeccity.wallcraft.security.internal.authentication;

import com.perfeccity.wallcraft.security.internal.accesspolicy.WallcraftRole;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** Initial application users created at start-up when absent (development and first deployment). */
@ConfigurationProperties(prefix = "wallcraft.security")
public record BootstrapUsersProperties(List<BootstrapUser> bootstrapUsers) {

    public BootstrapUsersProperties {
        bootstrapUsers = bootstrapUsers == null ? List.of() : List.copyOf(bootstrapUsers);
    }

    public record BootstrapUser(String username, String password, String displayName, WallcraftRole role) {
    }
}
