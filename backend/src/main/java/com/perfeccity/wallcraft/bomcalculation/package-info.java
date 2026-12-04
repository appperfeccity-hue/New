/**
 * BOM Calculation — shared business capability (no business authority).
 *
 * <p>Deterministic calculation, comparison, validation and variance reporting over immutable request DTOs
 * supplied by the calling authority. It owns no BOM, has no persistence, never changes quantities, never approves
 * or protects a BOM and never derives quantities from geometry (S2 §7.5, BR-103, AC-07, AC-45).
 */
@ApplicationModule(displayName = "BOM Calculation (shared capability)", allowedDependencies = {"infrastructure :: api"})
package com.perfeccity.wallcraft.bomcalculation;

import org.springframework.modulith.ApplicationModule;
