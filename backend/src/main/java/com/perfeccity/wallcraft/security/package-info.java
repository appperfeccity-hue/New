/**
 * Security — technical module (no business authority).
 *
 * <p>Authentication, role authorization and access enforcement, applied centrally (TR-40). It does not own
 * Product, Design or Project Truth and MUST NOT depend on any business module (TR-42). Having permission to
 * read information does not confer authority to modify it (BR-70); business modules still validate their own
 * commands and ownership rules (TR-31).
 */
@ApplicationModule(displayName = "Security", allowedDependencies = {})
package com.perfeccity.wallcraft.security;

import org.springframework.modulith.ApplicationModule;
