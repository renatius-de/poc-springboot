import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.plugins.quality.Checkstyle
import org.gradle.api.plugins.quality.CheckstyleExtension
import org.gradle.api.Project
import org.gradle.api.file.FileTree
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport
import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import info.solidsoft.gradle.pitest.PitestPluginExtension
import org.gradle.api.artifacts.VersionCatalogsExtension
import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.dependency.management) apply false
    alias(libs.plugins.protobuf) apply false
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.errorprone) apply false
    alias(libs.plugins.sonarqube)
    id("jacoco")
}

fun productionClassDirectories(project: Project): FileTree {
    val main = project.extensions.getByType<SourceSetContainer>().getByName("main")
    return main.output.asFileTree.matching {
        if (project.name == "grpc") {
            exclude("de/renatius/poc/springboot/grpc/v1/**")
        }
    }
}

fun productionSourceDirectories(project: Project): Set<File> =
    project.extensions.getByType<SourceSetContainer>().getByName("main").allSource.srcDirs

allprojects {
    group = "de.renatius.poc.springboot"
    version = "999.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }
}

dependencyLocking {
    lockAllConfigurations()
}

val aggregateJaCoCoReportPath =
    layout.buildDirectory.file(
        "reports/jacoco/aggregate/combined/jacocoAggregateReport.xml"
    ).get().asFile.absolutePath

subprojects {
    val catalog = rootProject.extensions.getByType<VersionCatalogsExtension>().named("libs")
    fun catalogVersion(name: String): String = catalog.findVersion(name).get().requiredVersion
    val springBootBom = catalog.findLibrary("spring-bom").get()

    apply(plugin = "java-library")
    apply(plugin = "checkstyle")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "info.solidsoft.pitest")
    apply(plugin = "net.ltgt.errorprone")
    apply(plugin = "jacoco")

    extensions.configure<CheckstyleExtension> {
        toolVersion = catalogVersion("checkstyle")
        configFile = rootProject.file("checkstyle/google_checks.xml")
    }

    tasks.withType<Checkstyle>().configureEach {
        isIgnoreFailures = false
        maxErrors = 0
        maxWarnings = 0
        val generatedSourcesDirectory = layout.buildDirectory.dir("generated").get().asFile.toPath()
        exclude { file -> file.file.toPath().startsWith(generatedSourcesDirectory) }
    }

    dependencies {
        add("implementation", platform(springBootBom))
        add("annotationProcessor", platform(springBootBom))
        add("testAnnotationProcessor", platform(springBootBom))
    }

    extensions.configure<DependencyManagementExtension> {
        imports {
            mavenBom("org.springframework.cloud:spring-cloud-dependencies:${catalogVersion("spring-cloud")}")
            mavenBom("io.opentelemetry.instrumentation:opentelemetry-instrumentation-bom:" + catalogVersion("opentelemetry-instrumentation"))
            mavenBom("org.springdoc:springdoc-openapi-bom:" + catalogVersion("springdoc"))
        }
        dependencies {
            dependency("com.google.code.findbugs:jsr305:${catalogVersion("findbugs-jsr305")}")
            dependency("org.mapstruct:mapstruct:${catalogVersion("mapstruct")}")
            dependency("org.mapstruct:mapstruct-processor:${catalogVersion("mapstruct")}")
            dependency("org.projectlombok:lombok-mapstruct-binding:${catalogVersion("lombok-mapstruct-binding")}")
            dependency("com.tngtech.archunit:archunit-junit5:${catalogVersion("archunit")}")
            dependency("io.swagger.core.v3:swagger-annotations-jakarta:${catalogVersion("swagger")}")
        }
    }

    dependencies {
        add("api", "org.jspecify:jspecify")
        add("compileOnly", "org.projectlombok:lombok")
        add("annotationProcessor", "org.projectlombok:lombok")
        add("annotationProcessor", "org.projectlombok:lombok-mapstruct-binding")
        add("annotationProcessor", "org.mapstruct:mapstruct-processor")
        add("annotationProcessor", "com.google.errorprone:error_prone_core:${catalogVersion("errorprone")}")
        if (project.name != "test-utils") {
            add("annotationProcessor", "com.uber.nullaway:nullaway:${catalogVersion("nullaway")}")
        }
        add("testCompileOnly", "org.projectlombok:lombok")
        add("testAnnotationProcessor", "org.projectlombok:lombok")
        add("testAnnotationProcessor", "com.google.errorprone:error_prone_core:${catalogVersion("errorprone")}")
        add("testRuntimeOnly", "org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(25)
        options.encoding = "UTF-8"
        options.compilerArgs.add("-parameters")
        options.compilerArgs.add("-XDshould-stop.ifError=FLOW")
        options.isFork = true
        options.forkOptions.jvmArgs = listOf(
            "--add-exports=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.file=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.main=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.model=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.parser=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.processing=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.util=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED",
            "--add-exports=jdk.compiler/com.sun.tools.javac.comp=ALL-UNNAMED",
            "--add-opens=jdk.compiler/com.sun.tools.javac.comp=ALL-UNNAMED"
        )
        val nullAwayEnabled = project.name != "test-utils" && !name.endsWith("TestJava")
        options.errorprone {
            if (nullAwayEnabled) {
                check("NullAway", CheckSeverity.ERROR)
                option("NullAway:JSpecifyMode", "true")
                option("NullAway:AnnotatedPackages", "de.renatius")
                option("NullAway:ExcludedClasses", "de\\.renatius\\.poc\\.springboot\\.grpc\\.v1\\..*")
                option("NullAway:UnannotatedSubPackages", "de.renatius.poc.springboot.grpc.v1")
            }
            disableWarningsInGeneratedCode.set(true)
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    val sourceSets = extensions.getByType<SourceSetContainer>()
    val integrationTest = sourceSets.create("integrationTest")
    integrationTest.compileClasspath += sourceSets["main"].output
    integrationTest.runtimeClasspath += sourceSets["main"].output
    configurations["integrationTestImplementation"].extendsFrom(
        configurations["implementation"],
        configurations["testImplementation"]
    )
    configurations["testCompileOnly"].extendsFrom(configurations["compileOnlyApi"])
    configurations["integrationTestCompileOnly"].extendsFrom(configurations["compileOnlyApi"])
    configurations["integrationTestAnnotationProcessor"].extendsFrom(
        configurations["annotationProcessor"],
        configurations["testAnnotationProcessor"]
    )
    configurations["testAnnotationProcessor"].exclude(
        group = "com.uber.nullaway",
        module = "nullaway"
    )
    configurations["integrationTestAnnotationProcessor"].exclude(
        group = "com.uber.nullaway",
        module = "nullaway"
    )
    configurations["integrationTestRuntimeOnly"].extendsFrom(
        configurations["runtimeOnly"],
        configurations["testRuntimeOnly"]
    )

    val integrationTestTask = tasks.register<Test>("integrationTest") {
        description = "Runs integration tests with the *IntegrationTest naming convention"
        group = "verification"
        testClassesDirs = integrationTest.output.classesDirs
        classpath = integrationTest.runtimeClasspath
        useJUnitPlatform()
        include("**/*IntegrationTest.class")
    }

    tasks.named<Test>("test") {
        finalizedBy(tasks.named("jacocoTestReport"))
    }

    integrationTestTask.configure {
        finalizedBy(tasks.named("jacocoIntegrationTestReport"))
    }

    tasks.named<JacocoReport>("jacocoTestReport") {
        dependsOn(tasks.named("test"))
        classDirectories.setFrom(productionClassDirectories(project))
        sourceDirectories.setFrom(productionSourceDirectories(project))
    }

    val jacocoIntegrationTestReport =
        tasks.register<JacocoReport>("jacocoIntegrationTestReport") {
            group = "verification"
            description = "Generates JaCoCo coverage for integration tests"
            dependsOn(integrationTestTask)
            executionData(layout.buildDirectory.file("jacoco/integrationTest.exec"))
            classDirectories.setFrom(productionClassDirectories(project))
            sourceDirectories.setFrom(productionSourceDirectories(project))
            reports {
                xml.required.set(true)
                html.required.set(true)
                xml.outputLocation.set(
                    layout.buildDirectory.file(
                        "reports/jacoco/integrationTest/jacocoIntegrationTestReport.xml"
                    )
                )
                html.outputLocation.set(
                    layout.buildDirectory.dir("reports/jacoco/integrationTest/html")
                )
            }
        }

    val jacocoCombinedReport =
        tasks.register<JacocoReport>("jacocoCombinedReport") {
            group = "verification"
            description = "Generates combined JaCoCo coverage for all test suites"
            onlyIf { project.name != "test-utils" }
            dependsOn(tasks.named("test"), integrationTestTask)
            executionData.from(
                layout.buildDirectory.file("jacoco/test.exec"),
                layout.buildDirectory.file("jacoco/integrationTest.exec")
            )
            classDirectories.setFrom(productionClassDirectories(project))
            sourceDirectories.setFrom(productionSourceDirectories(project))
            reports {
                xml.required.set(true)
                html.required.set(true)
                xml.outputLocation.set(
                    layout.buildDirectory.file(
                        "reports/jacoco/combined/jacocoCombinedReport.xml"
                    )
                )
                html.outputLocation.set(layout.buildDirectory.dir("reports/jacoco/combined/html"))
            }
        }

    val jacocoUnitCoverageVerification =
        tasks.register<JacocoCoverageVerification>("jacocoUnitCoverageVerification") {
            group = "verification"
            description = "Verifies at least 90% unit test line coverage"
            onlyIf { project.name != "test-utils" }
            dependsOn(tasks.named("test"))
            executionData(layout.buildDirectory.file("jacoco/test.exec"))
            classDirectories.setFrom(productionClassDirectories(project))
            sourceDirectories.setFrom(productionSourceDirectories(project))
            violationRules {
                rule {
                    limit {
                        counter = "LINE"
                        value = "COVEREDRATIO"
                        minimum = "0.90".toBigDecimal()
                    }
                }
            }
        }

    val jacocoIntegrationCoverageVerification =
        tasks.register<JacocoCoverageVerification>("jacocoIntegrationCoverageVerification") {
            group = "verification"
            description = "Verifies at least 90% integration test line coverage"
            onlyIf { project.name != "test-utils" }
            dependsOn(integrationTestTask)
            executionData(layout.buildDirectory.file("jacoco/integrationTest.exec"))
            classDirectories.setFrom(productionClassDirectories(project))
            sourceDirectories.setFrom(productionSourceDirectories(project))
            violationRules {
                rule {
                    limit {
                        counter = "LINE"
                        value = "COVEREDRATIO"
                        minimum = "0.90".toBigDecimal()
                    }
                }
            }
        }

    val jacocoCombinedCoverageVerification =
        tasks.register<JacocoCoverageVerification>("jacocoCombinedCoverageVerification") {
            group = "verification"
            description = "Verifies at least 90% combined test line coverage"
            onlyIf { project.name != "test-utils" }
            dependsOn(tasks.named("test"), integrationTestTask)
            executionData.from(
                layout.buildDirectory.file("jacoco/test.exec"),
                layout.buildDirectory.file("jacoco/integrationTest.exec")
            )
            classDirectories.setFrom(productionClassDirectories(project))
            sourceDirectories.setFrom(productionSourceDirectories(project))
            violationRules {
                rule {
                    limit {
                        counter = "LINE"
                        value = "COVEREDRATIO"
                        minimum = "0.90".toBigDecimal()
                    }
                }
            }
        }

    tasks.named("check") {
        dependsOn(tasks.withType<Checkstyle>())
        dependsOn("pitest")
        dependsOn(integrationTestTask)
        dependsOn(jacocoIntegrationTestReport)
        dependsOn(jacocoCombinedReport)
        dependsOn(jacocoUnitCoverageVerification)
        dependsOn(jacocoIntegrationCoverageVerification)
        dependsOn(jacocoCombinedCoverageVerification)
        dependsOn(
            rootProject.providers.provider {
                listOf(
                    "jacocoAggregateUnitTestReport",
                    "jacocoAggregateIntegrationTestReport",
                    "jacocoAggregateReport",
                    "jacocoAggregateCoverageVerification"
                ).map { taskName -> rootProject.tasks.named(taskName).get() }
            }
        )
    }
    tasks.withType<JacocoReport>().configureEach {
        reports {
            xml.required.set(true)
            html.required.set(true)
        }
    }

    extensions.configure<PitestPluginExtension> {
        pitestVersion.set(catalogVersion("pitest"))
        junit5PluginVersion.set(catalogVersion("pitest-junit5"))
        addJUnitPlatformLauncher.set(false)
        threads.set(4)
        targetClasses.set(setOf("${project.group}.*"))
        outputFormats.set(setOf("HTML", "XML"))
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    val testSourceDirectories = listOf("test", "integrationTest")
        .flatMap { sourceSetName -> sourceSets.getByName(sourceSetName).allSource.srcDirs }
        .filter { it.isDirectory }
        .toSet()

    sonar {
        properties {
            property("sonar.tests", testSourceDirectories)
            property("sonar.coverage.jacoco.xmlReportPaths", aggregateJaCoCoReportPath)
            property(
                "sonar.coverage.exclusions",
                listOf(
                    "**/test-utils/**",
                    "**/grpc/v1/**",
                    "**/*Test.java"
                )
            )
            if (project.name == "test-utils") {
                property("sonar.sources", emptyList<File>())
                property(
                    "sonar.java.test.binaries",
                    sourceSets.getByName("main").output.classesDirs.files +
                        sourceSets.getByName("test").output.classesDirs.files
                )
            }
        }
    }
}

val coverageProjects = subprojects.filter { it.name != "test-utils" }

fun registerAggregateReport(
    taskName: String,
    descriptionText: String,
    executionDataPath: String,
    testTaskName: String,
    reportPath: String
) = tasks.register<JacocoReport>(taskName) {
    group = "verification"
    description = descriptionText
    dependsOn(coverageProjects.map { it.tasks.named(testTaskName) })
    executionData.from(
        coverageProjects.map { it.layout.buildDirectory.file(executionDataPath) }
    )
    coverageProjects.forEach { coverageProject ->
        classDirectories.from(productionClassDirectories(coverageProject))
        sourceDirectories.from(productionSourceDirectories(coverageProject))
    }
    reports {
        xml.required.set(true)
        html.required.set(true)
        xml.outputLocation.set(layout.buildDirectory.file(reportPath))
        html.outputLocation.set(layout.buildDirectory.dir(reportPath.removeSuffix(".xml") + "-html"))
    }
}

registerAggregateReport(
    "jacocoAggregateUnitTestReport",
    "Generates aggregated JaCoCo coverage for unit tests",
    "jacoco/test.exec",
    "test",
    "reports/jacoco/aggregate/unit/jacocoAggregateUnitTestReport.xml"
)

registerAggregateReport(
    "jacocoAggregateIntegrationTestReport",
    "Generates aggregated JaCoCo coverage for integration tests",
    "jacoco/integrationTest.exec",
    "integrationTest",
    "reports/jacoco/aggregate/integration/jacocoAggregateIntegrationTestReport.xml"
)

val jacocoAggregateReport =
    tasks.register<JacocoReport>("jacocoAggregateReport") {
        group = "verification"
        description = "Generates aggregated JaCoCo coverage for all test suites"
        dependsOn(
            coverageProjects.flatMap { coverageProject ->
                listOf(
                    coverageProject.tasks.named("test"),
                    coverageProject.tasks.named("integrationTest")
                )
            }
        )
        executionData.from(
            coverageProjects.flatMap { coverageProject ->
                listOf(
                    coverageProject.layout.buildDirectory.file("jacoco/test.exec"),
                    coverageProject.layout.buildDirectory.file("jacoco/integrationTest.exec")
                )
            }
        )
        coverageProjects.forEach { coverageProject ->
            classDirectories.from(productionClassDirectories(coverageProject))
            sourceDirectories.from(productionSourceDirectories(coverageProject))
        }
        reports {
            xml.required.set(true)
            html.required.set(true)
            xml.outputLocation.set(
                layout.buildDirectory.file(
                    "reports/jacoco/aggregate/combined/jacocoAggregateReport.xml"
                )
            )
            html.outputLocation.set(
                layout.buildDirectory.dir("reports/jacoco/aggregate/combined/html")
            )
        }
    }

val jacocoAggregateCoverageVerification =
    tasks.register<JacocoCoverageVerification>("jacocoAggregateCoverageVerification") {
        group = "verification"
        description = "Verifies at least 90% combined project line coverage"
        dependsOn(jacocoAggregateReport)
        executionData.from(
            coverageProjects.flatMap { coverageProject ->
                listOf(
                    coverageProject.layout.buildDirectory.file("jacoco/test.exec"),
                    coverageProject.layout.buildDirectory.file("jacoco/integrationTest.exec")
                )
            }
        )
        coverageProjects.forEach { coverageProject ->
            classDirectories.from(productionClassDirectories(coverageProject))
            sourceDirectories.from(productionSourceDirectories(coverageProject))
        }
        violationRules {
            rule {
                limit {
                    counter = "LINE"
                    value = "COVEREDRATIO"
                    minimum = "0.90".toBigDecimal()
                }
            }
        }
    }

sonar {
    properties {
        property("sonar.organization", "renatius-de")
        property("sonar.projectKey", "renatius-de_poc-springboot")
        property("sonar.coverage.jacoco.xmlReportPaths", aggregateJaCoCoReportPath)
        property("sonar.qualitygate.wait", "true")
        property("sonar.qualitygate.timeout", "300")
    }
}

tasks.named("sonar") {
    dependsOn(jacocoAggregateReport)
}
