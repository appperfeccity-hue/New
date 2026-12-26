package com.perfeccity.wallcraft.security.internal.authentication;

import com.perfeccity.wallcraft.integration.PostgresContainerConfiguration;
import com.perfeccity.wallcraft.security.internal.accesspolicy.WallcraftRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Starts the application as production does: no profile, a real database password and no development users. */
@SpringBootTest(properties = {
        "spring.datasource.password=x7-Quartz-Lantern-29",
        "wallcraft.storage.type=filesystem",
        "wallcraft.storage.local-root=${java.io.tmpdir}/wallcraft-it-production"})
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class ProductionStartIntegrationTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    AppUserRepository users;
    @Autowired
    PasswordEncoder encoder;
    @Autowired
    DevelopmentUsersCheck check;

    @AfterEach
    void removeUsers() {
        users.deleteAll();
    }

    @Test
    void startsHealthyWithoutDevelopmentUsers() throws Exception {
        assertThat(users.count()).isZero();
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        for (String name : new String[] {"admin", "designer", "consultant"}) {
            mvc.perform(get("/api/security/me").with(httpBasic(name, name))).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void refusesADatabaseThatStillHoldsADevelopmentUser() {
        users.save(new AppUser("designer", encoder.encode("designer"), "Design User", WallcraftRole.DESIGNER));
        assertThatThrownBy(check::afterSingletonsInstantiated)
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("designer");
    }

    @Test
    void acceptsTheSameUsernameWithARealPassword() {
        users.save(new AppUser("admin", encoder.encode("x7-Quartz-Lantern-29"), "Admin", WallcraftRole.ADMIN));
        assertThatCode(check::afterSingletonsInstantiated).doesNotThrowAnyException();
    }
}
