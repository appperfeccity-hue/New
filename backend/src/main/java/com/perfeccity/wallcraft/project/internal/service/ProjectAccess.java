package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.project.internal.configuration.ProjectConfiguration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Data-level access to Project Truth records (N-01), owner decision C-09 option S-A: a project — with everything in
 * it, including its TPS documents — is accessible only to the Consultant who created it
 * ({@code project_configuration.created_by}). The role matrix ({@code AccessRules}) still decides who may use the
 * project namespace at all; this decides which records. Fails closed: no authenticated user, or a project without a
 * recorded creator, gives no access. Inaccessible projects are reported as not found so they cannot be enumerated.
 */
final class ProjectAccess {

    private ProjectAccess() {
    }

    static String currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null || !auth.isAuthenticated() ? null : auth.getName();
    }

    static boolean accessible(ProjectConfiguration p) {
        String user = currentUser();
        return user != null && user.equals(p.getCreatedBy());
    }
}
