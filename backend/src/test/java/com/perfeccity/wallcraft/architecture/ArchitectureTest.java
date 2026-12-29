package com.perfeccity.wallcraft.architecture;

import com.perfeccity.wallcraft.WallcraftApplication;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Enforces the module boundaries and the allowed dependency graph (Architecture Spec §4, §6). */
class ArchitectureTest {

    /** G4 v1.0 §11.1, Approved Module Dependencies. A change here is an architecture decision, not a test repair. */
    private static final Map<String, Set<String>> APPROVED = Map.of(
            "product", Set.of("infrastructure :: api"),
            "design", Set.of("product :: api", "bomcalculation :: api", "infrastructure :: api"),
            "project", Set.of("product :: api", "design :: api", "bomcalculation :: api", "tps :: api",
                    "infrastructure :: api"),
            "bomcalculation", Set.of("infrastructure :: api"),
            "tps", Set.of("infrastructure :: api"),
            "security", Set.of(),
            "infrastructure", Set.of());

    private final ApplicationModules modules = ApplicationModules.of(WallcraftApplication.class);

    @Test
    void verifiesModuleStructure() {
        modules.verify();
    }

    @Test
    void declaresExactlyTheSevenModules() {
        assertThat(modules.stream().map(ApplicationModule::getIdentifier).map(Object::toString))
                .containsExactlyInAnyOrder("product", "design", "project", "bomcalculation", "tps", "security",
                        "infrastructure");
    }

    /** {@code verify()} checks the code against the declarations; this checks the declarations against G4. */
    @Test
    void declaredDependenciesAreExactlyTheApprovedOnes() throws Exception {
        for (Map.Entry<String, Set<String>> module : APPROVED.entrySet()) {
            var declaration = Class.forName(WallcraftApplication.class.getPackageName() + "." + module.getKey()
                    + ".package-info").getAnnotation(org.springframework.modulith.ApplicationModule.class);
            assertThat(declaration).as(module.getKey() + " declares its dependencies").isNotNull();
            assertThat(declaration.allowedDependencies()).as(module.getKey())
                    .containsExactlyInAnyOrderElementsOf(module.getValue());
        }
    }

    @Test
    void noModuleDependsOnProject() {
        modules.stream()
                .filter(m -> !m.getIdentifier().toString().equals("project"))
                .forEach(m -> assertThat(m.getBootstrapDependencies(modules)
                        .map(d -> d.getIdentifier().toString())).doesNotContain("project"));
    }

    @Test
    void writesDocumentation() {
        new Documenter(modules).writeModulesAsPlantUml().writeIndividualModulesAsPlantUml().writeModuleCanvases();
    }
}
