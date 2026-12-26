package com.perfeccity.wallcraft.security.internal.configuration;

import com.perfeccity.wallcraft.WallcraftApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SafeSettingsInitializerTest {

    private static final String STRONG = "x7-Quartz-Lantern-29";

    private static MockEnvironment safe() {
        return new MockEnvironment()
                .withProperty("spring.datasource.username", "wallcraft")
                .withProperty("spring.datasource.password", STRONG);
    }

    @Test
    void acceptsRealPasswords() {
        MockEnvironment env = s3(STRONG);
        user(env, "asha", STRONG);
        assertThat(SafeSettingsInitializer.check(env)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "wallcraft", "WallCraft", "postgres"})
    void refusesMissingOrDefaultDatabasePassword(String password) {
        MockEnvironment env = safe().withProperty("spring.datasource.password", password);
        assertThat(SafeSettingsInitializer.check(env)).singleElement().asString().contains("WALLCRAFT_DB_PASSWORD");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "wallcraft-secret", "minioadmin"})
    void refusesMissingOrDefaultStorageSecret(String secret) {
        assertThat(SafeSettingsInitializer.check(s3(secret))).singleElement().asString()
                .contains("WALLCRAFT_S3_SECRET_KEY");
    }

    @Test
    void acceptsStorageCredentialsFromTheHostingProvider() {
        assertThat(SafeSettingsInitializer.check(safe().withProperty("wallcraft.storage.type", "s3"))).isEmpty();
    }

    @Test
    void refusesEveryUnsafeInitialUserWithoutPrintingPasswords() {
        MockEnvironment env = safe();
        user(env, "asha", STRONG);
        user(env, "ravi", "ravi", 1);
        user(env, "meera", "changeme", 2);
        assertThat(SafeSettingsInitializer.check(env)).hasSize(2)
                .anyMatch(p -> p.contains("'ravi'")).anyMatch(p -> p.contains("'meera'"))
                .noneMatch(p -> p.contains("changeme") || p.contains(STRONG));
    }

    @Test
    void allowsDefaultsOnlyInTheDevProfile() {
        MockEnvironment dev = new MockEnvironment().withProperty("spring.datasource.password", "wallcraft");
        user(dev, "admin", "admin");
        dev.setActiveProfiles("dev");
        assertThat(SafeSettingsInitializer.check(dev)).isEmpty();
        dev.setActiveProfiles("prod");
        assertThat(SafeSettingsInitializer.check(dev)).hasSize(2);
        dev.setActiveProfiles("dev", "prod");
        assertThat(SafeSettingsInitializer.check(dev)).singleElement().asString().contains("'dev' profile");
    }

    /** Hosting platforms usually pass settings as environment variables. */
    @Test
    void checksInitialUsersGivenAsEnvironmentVariables() {
        StandardEnvironment env = new StandardEnvironment();
        env.getPropertySources().replace(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
                new SystemEnvironmentPropertySource(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, Map.of(
                        "SPRING_DATASOURCE_PASSWORD", STRONG,
                        "WALLCRAFT_SECURITY_BOOTSTRAPUSERS_0_USERNAME", "admin",
                        "WALLCRAFT_SECURITY_BOOTSTRAPUSERS_0_PASSWORD", "admin")));
        ConfigurationPropertySources.attach(env);
        assertThat(SafeSettingsInitializer.check(env)).singleElement().asString().contains("'admin'");
    }

    /** The real application with its real configuration files and no settings: it must stop before the database. */
    @Test
    void theApplicationDoesNotStartWithoutSettings() {
        assertThatThrownBy(() -> new SpringApplicationBuilder(WallcraftApplication.class)
                .run("--server.port=0", "--spring.datasource.password="))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("WALLCRAFT_DB_PASSWORD").hasMessageContaining("is missing");
    }

    private static MockEnvironment s3(String secret) {
        return safe().withProperty("wallcraft.storage.type", "s3")
                .withProperty("wallcraft.storage.access-key", "wallcraft-app")
                .withProperty("wallcraft.storage.secret-key", secret);
    }

    private static void user(MockEnvironment env, String name, String password) {
        user(env, name, password, 0);
    }

    private static void user(MockEnvironment env, String name, String password, int i) {
        env.withProperty("wallcraft.security.bootstrap-users[" + i + "].username", name)
                .withProperty("wallcraft.security.bootstrap-users[" + i + "].password", password);
    }
}
