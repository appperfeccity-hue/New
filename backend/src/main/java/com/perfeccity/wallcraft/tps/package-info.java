/**
 * TPS Generation — shared technical document capability (no business authority).
 *
 * <p>Produces the Technical Production Specification from an immutable, Project-supplied protected request. The
 * dependency direction is strictly project → tps: TPS depends on no business module and never reads Project
 * repositories or tables (TR-20 to TR-23). It owns technical artifact metadata only (DR-17).
 */
@ApplicationModule(displayName = "TPS Generation (shared capability)", allowedDependencies = {"infrastructure :: api"})
package com.perfeccity.wallcraft.tps;

import org.springframework.modulith.ApplicationModule;
