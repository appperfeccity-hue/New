package com.perfeccity.wallcraft.security.internal.authorization;

import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

import static com.perfeccity.wallcraft.security.internal.accesspolicy.WallcraftRole.ADMIN;
import static com.perfeccity.wallcraft.security.internal.accesspolicy.WallcraftRole.CONSULTANT;
import static com.perfeccity.wallcraft.security.internal.accesspolicy.WallcraftRole.DESIGNER;

/**
 * Central role-authorization matrix (S2 §9.3, TR-30). URL prefixes are the module REST namespaces; security
 * depends on no module code.
 *
 * <pre>
 *  /api/product/**                 read: ADMIN, DESIGNER, CONSULTANT   write: ADMIN
 *  /api/design/library/published/** read: DESIGNER, CONSULTANT
 *  /api/design/**                  DESIGNER
 *  /api/project/**                 CONSULTANT
 *  /api/tps/**                     CONSULTANT
 * </pre>
 */
public final class AccessRules {

    private AccessRules() {
    }

    public static Customizer<AuthorizeHttpRequestsConfigurer<org.springframework.security.config.annotation.web.builders.HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> matrix() {
        return auth -> auth
                .requestMatchers("/error", "/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/security/me").authenticated()
                // Product Truth — Admin authority; permitted reads for Designer and Consultant.
                .requestMatchers(HttpMethod.GET, "/api/product/**").hasAnyRole(ADMIN.name(), DESIGNER.name(), CONSULTANT.name())
                .requestMatchers("/api/product/**").hasRole(ADMIN.name())
                // Design Truth — Designer authority; Consultant may read published designs only.
                .requestMatchers(HttpMethod.GET, "/api/design/library/published", "/api/design/library/published/**")
                .hasAnyRole(DESIGNER.name(), CONSULTANT.name())
                .requestMatchers("/api/design/**").hasRole(DESIGNER.name())
                // Project Truth — Consultant authority; TPS is Project Truth's capability.
                .requestMatchers("/api/project/**").hasRole(CONSULTANT.name())
                .requestMatchers("/api/tps/**").hasRole(CONSULTANT.name())
                .requestMatchers("/api/**").denyAll()
                .anyRequest().permitAll();
    }
}
