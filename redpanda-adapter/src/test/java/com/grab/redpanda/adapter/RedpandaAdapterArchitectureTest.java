package com.grab.redpanda.adapter;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;

class RedpandaAdapterArchitectureTest {

    @Test
    void redpandaAdapterMustRemainDecoupledFromDomainOutboxAndServices() {
        ClassFileImporter importer = new ClassFileImporter();
        ClassFileImporter withoutTests = importer.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = withoutTests.importPackages("com.grab.redpanda.adapter");

        ArchRule noDomainOutboxOrServiceDeps = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.grab.service..",
                        "com.grab.outbox..",
                        "com.grab.framework.outbox..",
                        "jakarta.persistence..",
                        "jakarta.servlet.."
                );

        noDomainOutboxOrServiceDeps.check(classes);
    }
}
