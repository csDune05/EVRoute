package com.evroute.charging;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.evroute.charging",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainMustRemainPureJava = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..application..",
                    "..infrastructure..",
                    "..presentation..",
                    "org.springframework..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "com.fasterxml.jackson..",
                    "tools.jackson..",
                    "org.apache.kafka..",
                    "java.sql.."
            );

    @ArchTest
    static final ArchRule commonMustRemainPureJava = noClasses()
            .that().resideInAPackage("..common..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..domain..",
                    "..application..",
                    "..infrastructure..",
                    "..presentation..",
                    "org.springframework..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "com.fasterxml.jackson..",
                    "tools.jackson..",
                    "org.apache.kafka..",
                    "java.sql.."
            );

    @ArchTest
    static final ArchRule applicationMustNotDependOnOuterLayersOrForbiddenFrameworks = noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..infrastructure..",
                    "..presentation..",
                    "jakarta.servlet..",
                    "org.springframework.web..",
                    "org.springframework.data..",
                    "org.springframework.jdbc..",
                    "org.springframework.kafka..",
                    "org.apache.kafka..",
                    "jakarta.persistence..",
                    "org.hibernate..",
                    "com.fasterxml.jackson..",
                    "tools.jackson..",
                    "java.sql.."
            );

    @ArchTest
    static final ArchRule presentationMustNotAccessInfrastructureDirectly = noClasses()
            .that().resideInAPackage("..presentation..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..infrastructure.."
            );

    @ArchTest
    static final ArchRule presentationMustNotAccessOutputPortsDirectly = noClasses()
            .that().resideInAPackage("..presentation..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..domain.port.out.."
            );

    @ArchTest
    static final ArchRule presentationMustNotDependOnUseCaseImplementations = noClasses()
            .that().resideInAPackage("..presentation..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..application.usecase.impl.."
            );

    @ArchTest
    static final ArchRule restControllersMustResideInPresentationRest = classes()
            .that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..presentation.rest..");

    @ArchTest
    static final ArchRule jpaEntitiesMustResideInInfrastructurePersistenceEntity = classes()
            .that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("..infrastructure.persistence.entity..");
}
