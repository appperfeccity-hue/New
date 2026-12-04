/**
 * Project — business-authority module. Authority: Consultant. Truth Domain: Project Truth.
 *
 * <p>Instantiates a published Design Template and owns the project configuration: actual dimensions, selected
 * finishes and variants, site adaptations, actual placement, the Consultant-owned Actual BOM and its lifecycle
 * (PREPARE → VALIDATE → APPROVE → PROTECT), TPS generation eligibility and the Project-to-TPS association.
 * No module depends on project.
 */
@ApplicationModule(displayName = "Project (Consultant · Project Truth)",
        allowedDependencies = {"product :: api", "design :: api", "bomcalculation :: api", "tps :: api",
                "infrastructure :: api"})
package com.perfeccity.wallcraft.project;

import org.springframework.modulith.ApplicationModule;
