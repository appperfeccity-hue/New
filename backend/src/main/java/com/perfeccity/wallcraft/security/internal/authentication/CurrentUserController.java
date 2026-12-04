package com.perfeccity.wallcraft.security.internal.authentication;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/security")
class CurrentUserController {

    private final AppUserRepository users;

    CurrentUserController(AppUserRepository users) {
        this.users = users;
    }

    record CurrentUser(String username, String displayName, String role) {
    }

    @GetMapping("/me")
    CurrentUser me(Authentication authentication) {
        return users.findById(authentication.getName())
                .map(u -> new CurrentUser(u.getUsername(), u.getDisplayName(), u.getRole().name()))
                .orElseThrow();
    }
}
