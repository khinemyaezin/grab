package com.grab.framework.messaging;

import com.grab.framework.messaging.message.BrokerHeaders;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition;
import org.junit.jupiter.api.Test;

class FrameworkMessagingArchitectureTest {

    @Test
    void messagingPortsMustRemainFrameworkAgnosticAndApiOnly() {
        ClassFileImporter importer = new ClassFileImporter();
        ClassFileImporter withoutTests = importer.withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = withoutTests.importPackages("com.grab.framework.messaging");

        ArchRule noTransportOrFrameworkDeps = ArchRuleDefinition.noClasses()
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "org.springframework..",
                        "org.apache.kafka..",
                        "com.fasterxml.jackson..",
                        "jakarta.servlet..",
                        "jakarta.persistence..",
                        "com.grab.service..",
                        "com.grab.redpanda.."
                );

        ArchCondition<JavaClass> apiOnlyTypes = new ArchCondition<>(
                "be an interface, record, enum, exception, or BrokerHeaders constants class"
        ) {
            @Override
            public void check(JavaClass javaClass, ConditionEvents events) {
                boolean isInterface = javaClass.isInterface();
                boolean isRecord = javaClass.isRecord();
                boolean isEnum = javaClass.isEnum();
                boolean isException = javaClass.isAssignableTo(Throwable.class);
                boolean isHeadersClass = javaClass.isEquivalentTo(BrokerHeaders.class);
                if (!isInterface && !isRecord && !isEnum && !isException && !isHeadersClass) {
                    String fullName = javaClass.getFullName();
                    String message = "Messaging port package must remain API-only; found concrete class " + fullName;
                    events.add(SimpleConditionEvent.violated(javaClass, message));
                }
            }
        };

        ArchRule strictlyApiOnly = ArchRuleDefinition.classes()
                .should(apiOnlyTypes);

        noTransportOrFrameworkDeps.check(classes);
        strictlyApiOnly.check(classes);
    }
}
