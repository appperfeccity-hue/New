package com.perfeccity.wallcraft.security.internal.configuration;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Refuses to start with missing or default passwords, before any connection is opened. Every start is treated as
 * production unless the {@code dev} profile is active, so a forgotten setting fails closed.
 *
 * <p>Messages name the setting, never its value. Registered in {@code META-INF/spring.factories}.
 */
public class SafeSettingsInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final String USERS = "wallcraft.security.bootstrap-users";

    /** Passwords published in this repository's development setup, or defaults of the products it uses. */
    private static final Set<String> KNOWN_DEFAULTS = Set.of("wallcraft", "wallcraft-secret", "postgres", "minioadmin",
            "admin", "designer", "consultant", "password", "changeme");

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        List<String> problems = check(context.getEnvironment());
        if (!problems.isEmpty()) {
            throw new IllegalStateException("WallCraft OS did not start because of unsafe settings:\n - "
                    + String.join("\n - ", problems)
                    + "\nFor local development only, activate the 'dev' profile.");
        }
    }

    static List<String> check(Environment env) {
        List<String> problems = new ArrayList<>();
        if (env.acceptsProfiles(Profiles.of("dev"))) {
            if (env.acceptsProfiles(Profiles.of("prod", "production"))) {
                problems.add("the 'dev' profile creates users with public passwords and cannot be combined with "
                        + "a production profile");
            }
            return problems;
        }
        checkPassword("Database password (WALLCRAFT_DB_PASSWORD)", env.getProperty("spring.datasource.password"),
                env.getProperty("spring.datasource.username"), problems);

        // Without an access key the S3 client uses the hosting provider's own credentials, which is allowed.
        if ("s3".equalsIgnoreCase(env.getProperty("wallcraft.storage.type"))
                && hasText(env.getProperty("wallcraft.storage.access-key"))) {
            checkPassword("Storage secret (WALLCRAFT_S3_SECRET_KEY)", env.getProperty("wallcraft.storage.secret-key"),
                    env.getProperty("wallcraft.storage.access-key"), problems);
        }
        for (int i = 0; env.containsProperty(USERS + "[" + i + "].username"); i++) {
            String username = env.getProperty(USERS + "[" + i + "].username");
            checkPassword("Password of initial user '" + username + "'",
                    env.getProperty(USERS + "[" + i + "].password"), username, problems);
        }
        return problems;
    }

    private static void checkPassword(String setting, String value, String account, List<String> problems) {
        if (!hasText(value)) {
            problems.add(setting + " is missing");
        } else if (KNOWN_DEFAULTS.contains(value.toLowerCase(Locale.ROOT)) || value.equalsIgnoreCase(account)) {
            problems.add(setting + " is a default or equals the account name");
        }
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
