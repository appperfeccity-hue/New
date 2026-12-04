/**
 * Design — business-authority module. Authority: Designer. Truth Domain: Design Truth.
 *
 * <p>Owns reusable Design Templates: Layout and wall structure, Zones, Placements, SKU references, the Designer-owned
 * Reference BOM and publication. Hosts the Mini CAD Geometry Processing Engine ({@code internal.geometry}) as a
 * technical capability. Consumes Product Truth read-only through {@code product :: api}. The Consultant consumes
 * published Design Templates through {@code design :: api} and can never modify them (BR-43).
 */
@ApplicationModule(displayName = "Design (Designer · Design Truth)",
        allowedDependencies = {"product :: api", "bomcalculation :: api", "infrastructure :: api"})
package com.perfeccity.wallcraft.design;

import org.springframework.modulith.ApplicationModule;
