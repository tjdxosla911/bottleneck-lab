package dev.m3.lab.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.onionArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The architecture is enforced by tests, not by convention.
 * Each lab (event, excel) is a hexagon: domain <- application <- adapters.
 * Everything shared (config, variant strategy, pool status, web helpers) lives in {@code global}.
 */
class HexagonalArchitectureTest {

    private static JavaClasses classes;

    @BeforeAll
    static void importClasses() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("dev.m3.lab");
    }

    @Test
    void event_lab_is_hexagonal() {
        hexagon("event");
    }

    @Test
    void excel_lab_is_hexagonal() {
        hexagon("excel");
    }

    @Test
    void query_lab_is_hexagonal() {
        hexagon("query");
    }

    @Test
    void progress_lab_is_hexagonal() {
        hexagon("progress");
    }

    @Test
    void dealer_lab_is_hexagonal() {
        hexagon("dealer");
    }

    @Test
    void visit_log_is_hexagonal() {
        hexagon("visit");
    }

    @Test
    void pms_is_hexagonal() {
        hexagon("pms");
    }

    @Test
    void demo_is_hexagonal() {
        hexagon("demo");
    }

    private static void hexagon(String lab) {
        String base = "dev.m3.lab." + lab;
        onionArchitecture()
                .domainModels(base + ".domain..")
                .applicationServices(base + ".application..")
                .adapter("web", base + ".adapter.in.web..")
                .adapter("schedule", base + ".adapter.in.schedule..")
                .adapter("out", base + ".adapter.out..")
                .withOptionalLayers(true)
                .check(classes);
    }

    @Test
    void domain_is_plain_java() {
        noClasses().that().resideInAPackage("dev.m3.lab.*.domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "org.hibernate..",
                        "com.querydsl..", "org.apache.poi..", "com.zaxxer..")
                .because("business rules must not depend on frameworks or infrastructure")
                .check(classes);
    }

    @Test
    void application_knows_no_infrastructure() {
        noClasses().that().resideInAPackage("dev.m3.lab.*.application..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "jakarta.persistence..", "org.hibernate..", "com.querydsl..", "org.apache.poi..",
                        "org.springframework.data..", "org.springframework.web..", "jakarta.servlet..", "java.net.http..",
                        "com.zaxxer..")
                .because("use cases talk to the outside world only through ports")
                .check(classes);
    }

    @Test
    void labs_are_independent() {
        slices().matching("dev.m3.lab.(event|excel|query|demo|progress|pms|dealer|visit)..").should().notDependOnEachOther().check(classes);
    }

    @Test
    void global_does_not_depend_on_any_lab() {
        noClasses().that().resideInAPackage("dev.m3.lab.global..")
                .should().dependOnClassesThat().resideInAnyPackage("dev.m3.lab.event..", "dev.m3.lab.excel..", "dev.m3.lab.query..", "dev.m3.lab.demo..", "dev.m3.lab.progress..", "dev.m3.lab.pms..", "dev.m3.lab.dealer..", "dev.m3.lab.visit..")
                .because("global holds what every lab shares; it must not know a lab")
                .check(classes);
    }

    @Test
    void only_the_pool_adapter_knows_hikari() {
        noClasses().that().resideOutsideOfPackage("dev.m3.lab.global.adapter.out.pool..")
                .should().dependOnClassesThat().resideInAPackage("com.zaxxer..")
                .check(classes);
    }

    @Test
    void jpa_entities_stay_in_persistence_adapters() {
        noClasses().that().resideOutsideOfPackage("..adapter.out.persistence..")
                .should().dependOnClassesThat().areAnnotatedWith(jakarta.persistence.Entity.class)
                .check(classes);
    }
}
