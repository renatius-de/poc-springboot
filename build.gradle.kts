import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.plugins.quality.Checkstyle
import org.gradle.api.plugins.quality.CheckstyleExtension
import org.gradle.api.plugins.quality.Pmd
import org.gradle.api.plugins.quality.PmdExtension
import org.gradle.api.Project
import org.gradle.process.CommandLineArgumentProvider
import org.gradle.api.file.FileTree
import org.gradle.api.tasks.JavaExec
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
import com.github.spotbugs.snom.SpotBugsExtension
import com.github.spotbugs.snom.SpotBugsTask

plugins {
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.dependency.management) apply false
    alias(libs.plugins.protobuf) apply false
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.errorprone) apply false
    alias(libs.plugins.sonarqube)
    alias(libs.plugins.spotbugs) apply false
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

    val generatedSourcesDirectory = layout.buildDirectory.dir("generated").get().asFile.toPath()

    tasks.withType<Checkstyle>().configureEach {
        isIgnoreFailures = false
        maxErrors = 0
        maxWarnings = 0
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
    apply(plugin = "pmd")
    apply(plugin = "com.github.spotbugs")

    extensions.configure<PmdExtension> {
        toolVersion = catalogVersion("pmd")
        ruleSets = listOf("category/java/errorprone.xml")
    }

    extensions.configure<SpotBugsExtension> {
        toolVersion.set(catalogVersion("spotbugs"))
    }

    val spotbugsAuxiliary = configurations.create("spotbugsAuxiliary") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
    dependencies.add(
        spotbugsAuxiliary.name,
        catalog.findLibrary("spotbugs-aux-guava").get()
    )

    tasks.withType<Pmd>().configureEach {
        ignoreFailures = false
        maxFailures = 0
        exclude { file -> file.file.toPath().startsWith(generatedSourcesDirectory) }
        reports {
            xml.required.set(true)
            html.required.set(false)
            xml.outputLocation.set(layout.buildDirectory.file("reports/pmd/${name}.xml"))
        }
    }

    tasks.withType<Pmd>().matching { it.name != "pmdMain" }.configureEach {
        ruleSets = emptyList()
        ruleSetFiles = files(rootProject.file("pmd/pmd-test-ruleset.xml"))
    }

    val cpd = configurations.create("cpd") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
    dependencies.add(cpd.name, catalog.findLibrary("pmd-cli").get())
    dependencies.add(cpd.name, catalog.findLibrary("pmd-java").get())

    val cpdReport = layout.buildDirectory.file("reports/cpd/cpdMain.xml")
    val cpdCheck = tasks.register<JavaExec>("cpdCheck") {
        group = "verification"
        description = "Detects copy-pasted code in main sources with PMD CPD"
        val mainJava = sourceSets.getByName("main").java.srcDirs.filter {
            it.isDirectory && !it.toPath().startsWith(generatedSourcesDirectory)
        }
        onlyIf { mainJava.isNotEmpty() }
        inputs.files(mainJava)
        outputs.file(cpdReport)
        classpath = cpd
        mainClass.set("net.sourceforge.pmd.cli.PmdCli")
        argumentProviders.add(CommandLineArgumentProvider {
            listOf("cpd", "--language", "java", "--minimum-tokens", "100", "--format", "xml",
                "--report-file", cpdReport.get().asFile.absolutePath) +
                mainJava.flatMap { listOf("--dir", it.absolutePath) }
        })
        doFirst { cpdReport.get().asFile.parentFile.mkdirs() }
    }

    tasks.withType<SpotBugsTask>().configureEach {
        ignoreFailures = false
        excludeFilter.set(rootProject.layout.projectDirectory.file("spotbugs/spotbugs-exclude.xml"))
        val sourceSetName = name.removePrefix("spotbugs").replaceFirstChar { it.lowercase() }
        val sourceSet = sourceSets.getByName(sourceSetName)
        auxClassPaths.setFrom(
            sourceSet.compileClasspath + sourceSet.runtimeClasspath - sourceSet.output + spotbugsAuxiliary
        )
        val reportLocation = layout.buildDirectory.file("reports/spotbugs/${name}.xml")
        reports.create("xml") {
            required.set(true)
            outputLocation.set(reportLocation)
        }
    }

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

    tasks.named("check") {
        dependsOn(tasks.withType<Checkstyle>())
        dependsOn(tasks.withType<Pmd>())
        dependsOn(cpdCheck)
        dependsOn(tasks.withType<SpotBugsTask>())
        dependsOn("pitest")
        dependsOn(integrationTestTask)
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

    val mainSourceDirectories = sourceSets.getByName("main").allSource.srcDirs
        .filter { it.isDirectory }
        .toSet()
    val testSourceDirectories = listOf("test", "integrationTest")
        .flatMap { sourceSetName -> sourceSets.getByName(sourceSetName).allSource.srcDirs }
        .filter { it.isDirectory }
        .toSet()
    val sourceSetsWithSources = listOf("main", "test", "integrationTest")
        .filter { name -> sourceSets.getByName(name).allSource.srcDirs.any { it.isDirectory } }
    val sonarSourceDirectories =
        if (project.name == "test-utils") setOf(projectDir) else mainSourceDirectories

    sonar {
        properties {
            property("sonar.sources", sonarSourceDirectories)
            property("sonar.tests", testSourceDirectories)
            // Explicit files only: the Java plugin does not expand wildcards in these report paths.
            property(
                "sonar.java.checkstyle.reportPaths",
                sourceSetsWithSources.map { "build/reports/checkstyle/$it.xml" }
            )
            if (project.name != "test-utils") {
                property(
                    "sonar.java.pmd.reportPaths",
                    sourceSetsWithSources.map { "build/reports/pmd/pmd${it.replaceFirstChar(Char::uppercaseChar)}.xml" }
                )
                property(
                    "sonar.java.spotbugs.reportPaths",
                    sourceSetsWithSources.map {
                        "build/reports/spotbugs/spotbugs${it.replaceFirstChar(Char::uppercaseChar)}.xml"
                    }
                )
            }
            // Module-relative paths: a root-level glob would also be resolved by the source-less root
            // module, which cannot match any of the sub-module report entries.
            property(
                "sonar.coverage.jacoco.xmlReportPaths",
                listOf(
                    "build/reports/jacoco/test/jacocoTestReport.xml",
                    "build/reports/jacoco/integrationTest/jacocoIntegrationTestReport.xml"
                )
            )
            if (project.name == "test-utils") {
                // Sources fall back to the module basedir, so exclude everything that is indexed as tests
                // or is not code; this keeps main and test file sets disjoint.
                property("sonar.exclusions", "src/test/**,build/**,**/*.kts")
                // The module has no main classes; its code is compiled as part of the test source set.
                property(
                    "sonar.java.binaries",
                    sourceSets.getByName("test").output.classesDirs.files
                )
                property(
                    "sonar.java.test.binaries",
                    sourceSets.getByName("main").output.classesDirs.files +
                        sourceSets.getByName("test").output.classesDirs.files
                )
            }
        }
    }
}

sonar {
    properties {
        property("sonar.organization", "renatius-de")
        property("sonar.projectKey", "renatius-de_poc-springboot")
        // TEMPORARY: quality gate build breaker disabled; restore to "true" to re-enable.
        property("sonar.qualitygate.wait", "false")
        property("sonar.qualitygate.timeout", "300")
        property("sonar.exclusions", "**/.github/**")
        // Flyway migrations are PostgreSQL; the PL/SQL analyzer needs an Oracle data dictionary.
        property("sonar.plsql.file.suffixes", "-")
        // The root module has no classes of its own; point it at the sub-module class output so the
        // bytecode lookup used for analysis caching is not empty.
        property("sonar.java.binaries", subprojects.map { it.layout.buildDirectory.dir("classes").get().asFile })
        property(
            "sonar.coverage.exclusions",
            listOf(
                "**/test-utils/**",
                "**/grpc/v1/**",
                "**/*Test.java"
            )
        )
    }
}
