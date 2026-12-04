/**
 * Infrastructure — technical module (no business authority).
 *
 * <p>Provides object storage connectivity, PDF rendering, configuration and observability.
 * It MUST NOT own Product, Design or Project records and MUST NOT depend on any module (TR-42).
 */
@ApplicationModule(displayName = "Infrastructure", allowedDependencies = {})
package com.perfeccity.wallcraft.infrastructure;

import org.springframework.modulith.ApplicationModule;
