package com.grab.archunit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

public final class ArchUnitSupport {

    private ArchUnitSupport() {
    }

    public static JavaClasses importProductionClasses(String... packages) {
        ClassFileImporter importer = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        return importer.importPackages(packages);
    }
}
