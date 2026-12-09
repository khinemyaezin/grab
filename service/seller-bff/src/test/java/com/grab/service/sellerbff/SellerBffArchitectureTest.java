package com.grab.service.sellerbff;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;

class SellerBffArchitectureTest {

    @Test
    void sellerBffProductionCodeMustNotDependDirectlyOnKafkaOrRedpandaAdapter() {
        ClassFileImporter importer = new ClassFileImporter();
        ClassFileImporter withoutTests = importer.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = withoutTests.importPackages("com.grab.service.sellerbff");

        ArchRule noDirectKafkaOrRedpandaDeps = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.apache.kafka..",
                        "org.springframework.kafka..",
                        "com.grab.redpanda..",
                        "com.grab.outbox.redpanda.."
                );

        noDirectKafkaOrRedpandaDeps.check(classes);
    }
}
