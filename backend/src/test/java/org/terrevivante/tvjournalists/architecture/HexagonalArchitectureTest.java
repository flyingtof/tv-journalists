package org.terrevivante.tvjournalists.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.data.repository.Repository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.RestController;
import org.terrevivante.tvjournalists.application.service.ThemeApplicationService;
import org.terrevivante.tvjournalists.application.service.UserApplicationService;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.type;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Enforces the hexagonal architecture described in CLAUDE.md on production classes.
 */
@AnalyzeClasses(
    packages = HexagonalArchitectureTest.ROOT,
    importOptions = ImportOption.DoNotIncludeTests.class
)
class HexagonalArchitectureTest {

    static final String ROOT = "org.terrevivante.tvjournalists";

    private static final String DOMAIN = ROOT + ".domain..";
    private static final String APPLICATION = ROOT + ".application..";
    private static final String INFRASTRUCTURE = ROOT + ".infrastructure..";
    private static final String PERSISTENCE = ROOT + ".infrastructure.persistence..";
    private static final String API = ROOT + ".api..";

    private static final String[] APPLICATION_DEPENDENCIES =
        {"java..", "jakarta.validation..", DOMAIN, APPLICATION};

    // --- Dependencies between layers ---

    @ArchTest
    static final ArchRule domain_is_pure_java =
        classes().that().resideInAPackage(DOMAIN)
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", DOMAIN);

    @ArchTest
    static final ArchRule application_is_framework_free =
        classes().that().resideInAPackage(APPLICATION)
            .and().doNotBelongToAnyOf(ThemeApplicationService.class, UserApplicationService.class)
            .should().onlyDependOnClassesThat().resideInAnyPackage(APPLICATION_DEPENDENCIES);

    /** Accepted exception: this service declares its transactions directly. */
    @ArchTest
    static final ArchRule theme_service_may_only_add_spring_transactions =
        classes().that().belongToAnyOf(ThemeApplicationService.class)
            .should().onlyDependOnClassesThat(resideInAnyPackage(APPLICATION_DEPENDENCIES)
                .or(resideInAnyPackage("org.springframework.transaction.annotation..")));

    /** Accepted exception: passwords are hashed through Spring Security's encoder interface. */
    @ArchTest
    static final ArchRule user_service_may_only_add_the_password_encoder =
        classes().that().belongToAnyOf(UserApplicationService.class)
            .should().onlyDependOnClassesThat(resideInAnyPackage(APPLICATION_DEPENDENCIES)
                .or(type(PasswordEncoder.class)));

    @ArchTest
    static final ArchRule api_goes_through_use_cases =
        noClasses().that().resideInAPackage(API)
            .should().dependOnClassesThat().resideInAnyPackage(
                INFRASTRUCTURE,
                ROOT + ".domain.port..",
                ROOT + ".application.port..",
                ROOT + ".application.service..");

    @ArchTest
    static final ArchRule infrastructure_does_not_know_the_api =
        noClasses().that().resideInAPackage(INFRASTRUCTURE)
            .should().dependOnClassesThat().resideInAPackage(API);

    @ArchTest
    static final ArchRule persistence_does_not_call_the_application_services =
        noClasses().that().resideInAPackage(PERSISTENCE)
            .should().dependOnClassesThat().resideInAnyPackage(
                ROOT + ".application.service..",
                ROOT + ".application.usecase..");

    @ArchTest
    static final ArchRule persistence_details_stay_in_persistence =
        noClasses().that().resideOutsideOfPackage(PERSISTENCE)
            .should().dependOnClassesThat().resideInAPackage(PERSISTENCE);

    // --- Where each kind of class lives ---

    @ArchTest
    static final ArchRule ports_are_interfaces =
        classes().that().resideInAnyPackage(ROOT + ".domain.port..", ROOT + ".application.port..")
            .should().beInterfaces();

    @ArchTest
    static final ArchRule use_cases_are_interfaces =
        classes().that().resideInAPackage(ROOT + ".application.usecase..")
            .should().beInterfaces()
            .andShould().haveSimpleNameEndingWith("UseCase");

    @ArchTest
    static final ArchRule commands_are_records =
        classes().that().resideInAPackage(ROOT + ".application.command..")
            .should().beRecords()
            .andShould().haveSimpleNameEndingWith("Command");

    @ArchTest
    static final ArchRule rest_controllers_live_in_the_api =
        classes().that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage(ROOT + ".api.controller..");

    @ArchTest
    static final ArchRule jpa_entities_live_in_persistence =
        classes().that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage(ROOT + ".infrastructure.persistence.entity..");

    @ArchTest
    static final ArchRule spring_data_repositories_live_in_persistence =
        classes().that().areAssignableTo(Repository.class)
            .should().resideInAPackage(ROOT + ".infrastructure.persistence.springdata..");
}
