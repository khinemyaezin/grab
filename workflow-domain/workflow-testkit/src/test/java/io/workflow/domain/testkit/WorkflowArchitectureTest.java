package io.workflow.domain.testkit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class WorkflowArchitectureTest {

    private static JavaClasses productionClasses;

    @BeforeAll
    static void importProductionClasses() {
        productionClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(
                        "io.workflow.domain.core",
                        "io.workflow.domain.definition",
                        "io.workflow.domain.engine",
                        "io.workflow.domain.runtime",
                        "io.workflow.domain.participant"
                );
    }

    @Test
    void productionModulesHaveZeroThirdPartyDependencies() {
        noClasses()
                .that().resideInAnyPackage(
                        "io.workflow.domain.core..",
                        "io.workflow.domain.definition..",
                        "io.workflow.domain.engine..",
                        "io.workflow.domain.runtime..",
                        "io.workflow.domain.participant.."
                )
                .should().dependOnClassesThat()
                .resideOutsideOfPackages("java..", "io.workflow.domain..")
                .check(productionClasses);
    }

    @Test
    void enforcesAcyclicModuleBoundaries() {
        noClasses()
                .that().resideInAPackage("io.workflow.domain.core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "io.workflow.domain.definition..",
                        "io.workflow.domain.engine..",
                        "io.workflow.domain.runtime..",
                        "io.workflow.domain.participant.."
                )
                .check(productionClasses);

        noClasses()
                .that().resideInAPackage("io.workflow.domain.definition..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "io.workflow.domain.engine..",
                        "io.workflow.domain.runtime..",
                        "io.workflow.domain.participant.."
                )
                .check(productionClasses);

        noClasses()
                .that().resideInAPackage("io.workflow.domain.engine..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "io.workflow.domain.runtime..",
                        "io.workflow.domain.participant.."
                )
                .check(productionClasses);

        noClasses()
                .that().resideInAPackage("io.workflow.domain.participant..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "io.workflow.domain.engine..",
                        "io.workflow.domain.runtime.."
                )
                .check(productionClasses);
    }

    @Test
    void workflowEngineRemainsPurelyDeterministic() {
        noClasses()
                .that().resideInAPackage("io.workflow.domain.engine..")
                .should().callMethod(Instant.class, "now")
                .orShould().callMethod(Clock.class, "systemUTC")
                .orShould().callMethod(Clock.class, "systemDefaultZone")
                .orShould().callMethod(System.class, "currentTimeMillis")
                .orShould().callMethod(UUID.class, "randomUUID")
                .orShould().callMethod(Math.class, "random")
                .check(productionClasses);
    }
}
