package com.perfeccity.wallcraft.architecture;

import com.perfeccity.wallcraft.WallcraftApplication;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

import static org.assertj.core.api.Assertions.assertThat;

/** Enforces the module boundaries and the allowed dependency graph (Architecture Spec §4, §6). */
class ArchitectureTest {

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
