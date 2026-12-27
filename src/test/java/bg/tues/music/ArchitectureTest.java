package bg.tues.music;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "bg.tues.music", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    @ArchTest
    static final ArchRule webMustNotDependOnRepository = noClasses()
            .that().resideInAPackage("bg.tues.music.web..")
            .should().dependOnClassesThat().resideInAPackage("bg.tues.music.repository..");

    @ArchTest
    static final ArchRule serviceMustNotDependOnWeb = noClasses()
            .that().resideInAPackage("bg.tues.music.service..")
            .should().dependOnClassesThat().resideInAPackage("bg.tues.music.web..");

    @ArchTest
    static final ArchRule modelMustNotDependOnOtherLayers = noClasses()
            .that().resideInAPackage("bg.tues.music.model..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "bg.tues.music.web..",
                    "bg.tues.music.service..",
                    "bg.tues.music.repository..",
                    "bg.tues.music.config..");

    @ArchTest
    static final ArchRule applicationPackagesMustBeAcyclic =
            slices().matching("bg.tues.music.(*)..").should().beFreeOfCycles();
}
