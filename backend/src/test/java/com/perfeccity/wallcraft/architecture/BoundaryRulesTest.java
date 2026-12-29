package com.perfeccity.wallcraft.architecture;

import com.perfeccity.wallcraft.project.api.ProjectReference;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;
import org.springframework.context.event.EventListener;
import org.springframework.data.repository.Repository;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * API boundary, persistence ownership and business separation rules (L3 §14.2, S2 §19.2/§19.3, TR-50 to TR-54,
 * GR-81/GR-82, AC-15) that {@code ApplicationModules.verify()} does not express on its own.
 */
class BoundaryRulesTest {

    private static final String ROOT = "com.perfeccity.wallcraft";
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);

    // ------------------------------------------------------------------ API boundary

    @Test
    void publicApisExposeNoEntities() {
        noClasses().that().resideInAPackage(ROOT + ".*.api..")
                .should().beAnnotatedWith(Entity.class)
                .because("JPA entities are never shared across modules (TR-52)")
                .check(CLASSES);
    }

    @Test
    void publicApisExposeNoRepositories() {
        noClasses().that().resideInAPackage(ROOT + ".*.api..")
                .should().beAssignableTo(Repository.class)
                .because("repositories are never exposed (TR-53)")
                .check(CLASSES);
    }

    @Test
    void publicApisDoNotDependOnInternals() {
        noClasses().that().resideInAPackage(ROOT + ".*.api..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".*.internal..")
                .because("published interfaces carry immutable DTOs only (TR-50, TR-51)")
                .check(CLASSES);
    }

    // ------------------------------------------------------------------ persistence ownership

    @Test
    void entitiesAndRepositoriesAreModuleInternal() {
        classes().that().areAnnotatedWith(Entity.class).should().resideInAPackage(ROOT + ".*.internal..")
                .check(CLASSES);
        classes().that().areAssignableTo(Repository.class).and().areInterfaces()
                .should().resideInAPackage(ROOT + ".*.internal..")
                .because("repositories are module-internal and never exposed (TR-53, DR-32)")
                .check(CLASSES);
    }

    @Test
    void bomCalculationHasNoPersistence() {
        noClasses().that().resideInAPackage(ROOT + ".bomcalculation..")
                .should().beAnnotatedWith(Entity.class).orShould().beAssignableTo(Repository.class)
                .orShould().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..",
                        "org.springframework.data..", "org.springframework.jdbc..")
                .because("BOM Calculation owns neither BOM (S2 §7.5 a–f)")
                .check(CLASSES);
    }

    @Test
    void tpsHasNoAccessToProject() {
        noClasses().that().resideInAPackage(ROOT + ".tps..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".project..")
                .because("TPS receives data only through the request contract (TR-20 to TR-23)")
                .check(CLASSES);
    }

    /** Any reference counts, so an event listener cannot hide a reversed dependency. */
    @Test
    void nothingOutsideProjectRefersToProject() {
        ArchRule rule = noClasses().that().resideOutsideOfPackage(ROOT + ".project..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".project..")
                .because("no module depends on project, directly or through an event listener (G4 §11.3)");
        rule.check(CLASSES);
        assertThat(rule.evaluate(new ClassFileImporter().importClasses(ListensToProject.class)).hasViolation())
                .as("the rule finds an event listener").isTrue();
    }

    /** Not a bean. It only proves that the rule above detects a listener. */
    private static final class ListensToProject {
        @EventListener
        void on(ProjectReference changed) {
        }
    }

    @Test
    void onlyDesignLocksProductRoles() {
        noClasses().that().resideOutsideOfPackages(ROOT + ".design..", ROOT + ".product..")
                .should().dependOnClassesThat().haveSimpleName("ProductRoleLockApi")
                .because("only Design publication may lock a Product Role (ADR AB-01 §3.2)")
                .check(CLASSES);
    }

    // ------------------------------------------------------------------ business separation

    @Test
    void geometryEngineIsIndependentOfBusinessConcepts() {
        noClasses().that().resideInAPackage(ROOT + ".design.internal.geometry..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + ".design.internal.zone..", ROOT + ".design.internal.placement..",
                        ROOT + ".design.internal.referencebom..", ROOT + ".design.internal.skuassociation..",
                        ROOT + ".design.internal.persistence..", ROOT + ".product..", ROOT + ".bomcalculation..",
                        ROOT + ".project..", ROOT + ".tps..", "jakarta.persistence..", "org.springframework.data..")
                .because("geometry defines shapes and topology only; Zones, placements, SKUs and BOMs are "
                        + "business associations made after validation (GR-01, GR-81, GR-82)")
                .check(CLASSES);
    }

    @Test
    void noBomIsDerivedFromGeometry() {
        noClasses().that().resideInAnyPackage(ROOT + ".bomcalculation..", ROOT + ".design.internal.referencebom..",
                        ROOT + ".project.internal.actualbom..")
                .should().dependOnClassesThat().resideInAPackage(ROOT + ".design.internal.geometry..")
                .because("BOM quantities are never generated from geometry (AC-26, CPD-09)")
                .check(CLASSES);
    }
}
