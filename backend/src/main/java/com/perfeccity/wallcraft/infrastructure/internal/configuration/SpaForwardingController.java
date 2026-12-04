package com.perfeccity.wallcraft.infrastructure.internal.configuration;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the React single-page application for client-side routes when the frontend build is bundled
 * with the backend (docker image). API routes live under /api and are never forwarded.
 */
@Controller
class SpaForwardingController {

    @GetMapping({"/", "/admin/**", "/designer/**", "/consultant/**", "/login"})
    String forward() {
        return "forward:/index.html";
    }
}
