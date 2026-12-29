package co.com.proteccion.cis.retiros;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Reglas de dependencia de CLAUDE.md. Las capas aún vacías se aceptan hasta que tengan clases. */
@AnalyzeClasses(packages = "co.com.proteccion.cis.retiros", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

    private static final String BASE = "co.com.proteccion.cis.retiros.";

    @ArchTest
    static final ArchRule modeloSoloDependeDelJdk = classes()
            .that().resideInAPackage(BASE + "domain.model..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", BASE + "domain.model..");

    @ArchTest
    static final ArchRule puertosSoloUsanElModelo = classes()
            .that().resideInAPackage(BASE + "domain.port..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                    "java..", BASE + "domain.model..", BASE + "domain.port..");

    @ArchTest
    static final ArchRule adaptadoresDeSalidaSoloUsanElDominio = noClasses()
            .that().resideInAnyPackage(BASE + "infrastructure.persistence..", BASE + "infrastructure.calendario..")
            .should().dependOnClassesThat().resideInAnyPackage(BASE + "application..", BASE + "infrastructure.web..");

    @ArchTest
    static final ArchRule dominioSinFrameworksNiOtrasCapas = classes()
            .that().resideInAPackage(BASE + "domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                    "java.lang..", "java.math..", "java.time..", "java.util..", BASE + "domain..");

    @ArchTest
    static final ArchRule aplicacionSinFrameworksNiInfraestructura = classes()
            .that().resideInAPackage(BASE + "application..")
            .should().onlyDependOnClassesThat().resideInAnyPackage(
                    "java.lang..", "java.math..", "java.time..", "java.util..", BASE + "domain..", BASE + "application..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule comandosNoUsanConsultas = noClasses()
            .that().resideInAPackage(BASE + "application.command..")
            .should().dependOnClassesThat().resideInAPackage(BASE + "application.query..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule consultasNoUsanComandos = noClasses()
            .that().resideInAPackage(BASE + "application.query..")
            .should().dependOnClassesThat().resideInAPackage(BASE + "application.command..")
            .allowEmptyShould(true);

    @ArchTest
    static final ArchRule consultasNoEscriben = noClasses()
            .that().resideInAPackage(BASE + "application.query..")
            .should().dependOnClassesThat().haveFullyQualifiedName(BASE + "domain.port.RegistroSimulaciones");

    @ArchTest
    static final ArchRule comandosNoUsanElPuertoDeLectura = noClasses()
            .that().resideInAPackage(BASE + "application.command..")
            .should().dependOnClassesThat().haveFullyQualifiedName(BASE + "domain.port.ConsultaSimulaciones");

    @ArchTest
    static final ArchRule permisosSoloDependenDelJdk = classes()
            .that().resideInAPackage(BASE + "application.seguridad..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", BASE + "application.seguridad..");

    @ArchTest
    static final ArchRule seguridadHttpNoUsaOtrosAdaptadores = noClasses()
            .that().resideInAPackage(BASE + "infrastructure.seguridad..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    BASE + "domain..", BASE + "infrastructure.web..", BASE + "infrastructure.persistence..");

    @ArchTest
    static final ArchRule webNoUsaPersistencia = noClasses()
            .that().resideInAPackage(BASE + "infrastructure.web..")
            .should().dependOnClassesThat().resideInAPackage(BASE + "infrastructure.persistence..")
            .allowEmptyShould(true);
}
