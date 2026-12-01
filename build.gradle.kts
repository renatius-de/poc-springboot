import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.testing.Test
import io.spring.gradle.dependencymanagement.dsl.DependencyManagementExtension
import info.solidsoft.gradle.pitest.PitestPluginExtension
import org.gradle.api.artifacts.VersionCatalogsExtension
import net.ltgt.gradle.errorprone.ErrorProneOptions
import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone

plugins {
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.dependency.management) apply false
    alias(libs.plugins.protobuf) apply false
    alias(libs.plugins.pitest) apply false
    alias(libs.plugins.errorprone) apply false
    id("jacoco")
}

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

    apply(plugin = "java-library")
    apply(plugin = "io.spring.dependency-management")
    apply(plugin = "info.solidsoft.pitest")
    apply(plugin = "net.ltgt.errorprone")
    apply(plugin = "jacoco")

    extensions.configure<DependencyManagementExtension> {
        imports {
            mavenBom("com.fasterxml.jackson:jackson-bom:${catalogVersion("jackson2")}")
            mavenBom("tools.jackson:jackson-bom:${catalogVersion("jackson3")}")
            mavenBom("org.springframework.boot:spring-boot-dependencies:${catalogVersion("spring-bom")}")
            mavenBom("org.springframework.cloud:spring-cloud-dependencies:${catalogVersion("spring-cloud")}")
            mavenBom("org.springframework.grpc:spring-grpc-dependencies:${catalogVersion("spring-grpc")}")
        }
        dependencies {
            dependency("org.testcontainers:testcontainers-junit-jupiter:${catalogVersion("testcontainers")}")
            dependency("org.testcontainers:testcontainers-postgresql:${catalogVersion("testcontainers")}")
            dependency("org.testcontainers:testcontainers-mongodb:${catalogVersion("testcontainers")}")
            dependency("io.opentelemetry.instrumentation:opentelemetry-instrumentation-annotations:${catalogVersion("opentelemetry-instrumentation")}")
            dependency("com.google.code.findbugs:jsr305:${catalogVersion("findbugs-jsr305")}")
            dependency("org.mapstruct:mapstruct:${catalogVersion("mapstruct")}")
            dependency("org.mapstruct:mapstruct-processor:${catalogVersion("mapstruct")}")
            dependency("org.projectlombok:lombok-mapstruct-binding:${catalogVersion("lombok-mapstruct-binding")}")
            dependency("com.tngtech.archunit:archunit-junit5:${catalogVersion("archunit")}")
            dependency("org.springdoc:springdoc-openapi-starter-webmvc-ui:${catalogVersion("springdoc")}")
            dependency("org.springdoc:springdoc-openapi-starter-common:${catalogVersion("springdoc")}")
            dependency("io.swagger.core.v3:swagger-annotations-jakarta:${catalogVersion("swagger")}")
            dependency("org.springdoc:springdoc-openapi-starter-webmvc-api:${catalogVersion("springdoc")}")
        }
    }

    dependencies {
        add("api", "org.jspecify:jspecify")
        add("compileOnly", "org.projectlombok:lombok")
        add("annotationProcessor", "org.projectlombok:lombok")
        add("annotationProcessor", "org.projectlombok:lombok-mapstruct-binding")
        add("annotationProcessor", "org.mapstruct:mapstruct-processor")
        add("annotationProcessor", "com.google.errorprone:error_prone_core:${catalogVersion("errorprone")}")
        add("annotationProcessor", "com.uber.nullaway:nullaway:${catalogVersion("nullaway")}")
        add("testCompileOnly", "org.projectlombok:lombok")
        add("testAnnotationProcessor", "org.projectlombok:lombok")
        add("testAnnotationProcessor", "com.google.errorprone:error_prone_core:${catalogVersion("errorprone")}")
        add("testAnnotationProcessor", "com.uber.nullaway:nullaway:${catalogVersion("nullaway")}")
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
        options.errorprone {
            check("NullAway", CheckSeverity.ERROR)
            option("NullAway:JSpecifyMode", "true")
            option("NullAway:AnnotatedPackages", "de.renatius")
            option("NullAway:ExcludedClasses", "de\\.renatius\\.poc\\.springboot\\.grpc\\.v1\\..*")
            option("NullAway:UnannotatedSubPackages", "de.renatius.poc.springboot.grpc.v1")
            disableWarningsInGeneratedCode.set(true)
        }
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        finalizedBy(tasks.named("jacocoTestReport"))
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
    configurations["integrationTestRuntimeOnly"].extendsFrom(
        configurations["runtimeOnly"],
        configurations["testRuntimeOnly"]
    )

    val integrationTestTask = tasks.register<Test>("integrationTest") {
        description = "Runs integration tests with the *IT naming convention"
        group = "verification"
        testClassesDirs = integrationTest.output.classesDirs
        classpath = integrationTest.runtimeClasspath
        useJUnitPlatform()
        include("**/*IT.class")
    }

    tasks.named("check") {
        dependsOn("pitest")
        dependsOn(integrationTestTask)
    }

    tasks.withType<JacocoReport>().configureEach {
        dependsOn(tasks.withType<Test>())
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
}
