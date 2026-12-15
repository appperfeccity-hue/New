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
 *  /api/project/**                 CONSULTANT (record-level: own projects only, enforced by the project module)
 *  /api/tps/**                     nobody: TPS documents are reached only through their project (N-01)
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
                // Project Truth — Consultant authority; TPS is Project Truth's capability. TPS documents are served
                // only through /api/project/projects/{id}/tps/..., where the project module checks record access
                // (N-01, C-09 S-A); the direct /api/tps/** routes fall through to denyAll.
                .requestMatchers("/api/project/**").hasRole(CONSULTANT.name())
                .requestMatchers("/api/**").denyAll()
                .anyRequest().permitAll();
    }
}
