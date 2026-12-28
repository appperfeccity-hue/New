package com.perfeccity.wallcraft.project.internal.placement;

import com.perfeccity.wallcraft.project.internal.service.ProjectCommands;
import com.perfeccity.wallcraft.project.internal.service.ProjectViews;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * WP-1 (OWN-1, owner instruction 2026-12-07): a project placement is a read-only copy of the Designer-authored
 * placement. These checks guard the domain, command and API types against a mutation path or a rotation/orientation
 * attribute being (re)introduced (WP-1 specification §7.A, U-1 to U-4).
 */
class ProjectPlacementImmutabilityTest {

    private static final String ROOT = "com.perfeccity.wallcraft";
    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(ROOT);
    private static final Pattern ROTATION = Pattern.compile("rotat|orient|angle|heading", Pattern.CASE_INSENSITIVE);

    // ------------------------------------------------------------------ U-1

    @Test
    void projectPlacementDeclaresOnlyGettersBesidesItsConstructors() {
        List<String> methods = new ArrayList<>();
        for (Method m : ProjectPlacement.class.getDeclaredMethods()) {
            if (m.isSynthetic() || Modifier.isPrivate(m.getModifiers())) {
                continue;
            }
            methods.add(m.getName());
            assertThat(m.getParameterCount()).as(m.getName() + " takes no arguments").isZero();
            assertThat(m.getName()).as(m.getName() + " is a getter").startsWith("get");
            assertThat(m.getReturnType()).as(m.getName() + " returns a value").isNotEqualTo(void.class);
        }
        assertThat(methods).containsExactlyInAnyOrder("getId", "getConfigurationDesignId", "getSourcePlacementId",
                "getSourceLayoutId", "getSourceZoneId", "getDesignSkuId", "getSkuId", "getClassification",
                "getXMm", "getYMm", "getNotes");
    }

    @Test
    void noProjectPlacementFieldIsAssignedOutsideItsConstructors() {
        JavaClass placement = CLASSES.get(ProjectPlacement.class);
        List<String> writes = new ArrayList<>();
        for (JavaMethod m : placement.getMethods()) {
            m.getFieldAccesses().stream()
                    .filter(a -> a.getAccessType() == JavaFieldAccess.AccessType.SET)
                    .map(JavaAccess::getDescription)
                    .forEach(writes::add);
        }
        assertThat(writes).as("field writes in ProjectPlacement methods").isEmpty();
        // No other production class writes a ProjectPlacement field either.
        List<String> foreign = new ArrayList<>();
        for (JavaClass c : CLASSES) {
            if (c.equals(placement)) {
                continue;
            }
            c.getFieldAccessesFromSelf().stream()
                    .filter(a -> a.getAccessType() == JavaFieldAccess.AccessType.SET)
                    .filter(a -> a.getTargetOwner().equals(placement))
                    .map(JavaAccess::getDescription)
                    .forEach(foreign::add);
        }
        assertThat(foreign).as("ProjectPlacement field writes from other classes").isEmpty();
    }

    @Test
    void everyProjectPlacementColumnIsNonUpdatable() {
        for (Field f : ProjectPlacement.class.getDeclaredFields()) {
            if (f.isSynthetic() || f.isAnnotationPresent(jakarta.persistence.Id.class)) {
                continue;
            }
            jakarta.persistence.Column column = f.getAnnotation(jakarta.persistence.Column.class);
            assertThat(column).as(f.getName() + " is a mapped column").isNotNull();
            assertThat(column.updatable()).as(f.getName() + " is non-updatable").isFalse();
        }
    }

    // ------------------------------------------------------------------ U-2

    @Test
    void variantSelectionPolicyIsAbsentAndUnreferenced() {
        assertThatThrownBy(() -> Class.forName(ROOT + ".project.internal.finishes.VariantSelectionPolicy"))
                .isInstanceOf(ClassNotFoundException.class);
        noClasses().should().dependOnClassesThat().haveSimpleName("VariantSelectionPolicy")
                .because("the Consultant has no variant replacement path (WP-1, OWN-1)")
                .check(CLASSES);
    }

    // ------------------------------------------------------------------ U-3

    @Test
    void projectCommandsDeclareNoPlacementCommand() {
        List<String> records = new ArrayList<>();
        for (Class<?> c : ProjectCommands.class.getDeclaredClasses()) {
            assertThat(c.getSimpleName()).as("command type name").doesNotContainIgnoringCase("placement");
            if (c.isRecord()) {
                records.add(c.getSimpleName());
                assertThat(Arrays.stream(c.getRecordComponents()).map(RecordComponent::getName))
                        .as(c.getSimpleName() + " carries no placement coordinates")
                        .doesNotContain("xMm", "yMm", "placementId");
            }
        }
        assertThat(records).containsExactlyInAnyOrder("CreateProject", "UpdateProject", "StateWall",
                "EnterWall", "ResizeZones", "ZoneSize", "ChooseColour", "IncludeItem", "CheckFurniture", "ProtectBom",
                "AddAdaptation", "ActualBomLineCommand");
    }

    // ------------------------------------------------------------------ U-4

    @Test
    void noRotationOrOrientationAttributeInPlacementApiCommandsOrEntity() {
        // The checked types are listed explicitly (class literals), so a rename or removal fails compilation or
        // the expectations below; the guard cannot pass on an empty set.
        Map<Class<?>, List<String>> names = new java.util.LinkedHashMap<>();
        names.put(ProjectViews.PlacementDetail.class, memberNames(ProjectViews.PlacementDetail.class));
        for (Class<?> c : ProjectCommands.class.getDeclaredClasses()) {
            if (c.isRecord()) {
                names.put(c, memberNames(c));
            }
        }
        names.put(ProjectPlacement.class, memberNames(ProjectPlacement.class));

        assertThat(names).hasSize(14);
        assertThat(names.get(ProjectViews.PlacementDetail.class)).contains("placementId", "skuId", "xMm", "yMm");
        assertThat(names.get(ProjectPlacement.class)).contains("skuId", "xMm", "yMm", "getXMm");
        names.forEach((type, members) -> {
            assertThat(members).as(type.getSimpleName() + " members").isNotEmpty();
            assertThat(members).as(type.getSimpleName() + " has no rotation/orientation member")
                    .noneMatch(n -> ROTATION.matcher(n).find());
        });
    }

    /** Record components, declared fields and declared methods of a type. */
    private static List<String> memberNames(Class<?> type) {
        List<String> names = new ArrayList<>();
        if (type.isRecord()) {
            Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).forEach(names::add);
        }
        Arrays.stream(type.getDeclaredFields()).filter(f -> !f.isSynthetic()).map(Field::getName).forEach(names::add);
        Arrays.stream(type.getDeclaredMethods()).filter(m -> !m.isSynthetic()).map(Method::getName).forEach(names::add);
        return names;
    }
}
