import net.ltgt.gradle.errorprone.CheckSeverity
import net.ltgt.gradle.errorprone.errorprone
import net.ltgt.gradle.nullaway.nullaway

plugins {
    java
    alias(libs.plugins.errorprone)
    alias(libs.plugins.nullaway)
    alias(libs.plugins.spotless)
    alias(libs.plugins.spotbugs)
}

group = "hu.andrastim.velocity"

java {
    // velocity-api 4.x is published for Java 25 only
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

val mockitoAgent = configurations.create("mockitoAgent")

dependencies {
    compileOnly(libs.velocity.api)

    errorprone(libs.errorprone.core)
    errorprone(libs.nullaway)

    testImplementation(libs.velocity.api)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.assertj)
    testImplementation(libs.mockito)
    testRuntimeOnly(libs.junit.platform.launcher)
    mockitoAgent(libs.mockito) { isTransitive = false }
}

nullaway {
    onlyNullMarked = true
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
    options.compilerArgs.addAll(listOf("-Xlint:all,-classfile,-processing", "-Werror"))
    options.errorprone {
        disableWarningsInGeneratedCode = true
        allErrorsAsWarnings = false
        nullaway {
            severity = CheckSeverity.ERROR
        }
    }
}

tasks.processResources {
    val pluginVersion = project.version.toString()
    inputs.property("version", pluginVersion)
    filesMatching("velocity-plugin.json") { expand("version" to pluginVersion) }
}

tasks.jar {
    manifest {
        attributes("Implementation-Title" to project.name, "Implementation-Version" to project.version)
    }
}

tasks.test {
    useJUnitPlatform()
    // Mockito as a declared agent: the JDK refuses agents loaded at runtime in a future release
    val agent: FileCollection = mockitoAgent
    jvmArgumentProviders.add(CommandLineArgumentProvider { listOf("-javaagent:${agent.singleFile}") })
}

spotbugs {
    excludeFilter = layout.projectDirectory.file("config/spotbugs/exclude.xml")
}

spotless {
    java {
        googleJavaFormat(
            libs.versions.google.java.format
                .get(),
        )
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
    kotlinGradle {
        ktlint()
    }
    format("misc") {
        target("*.md", ".github/**/*.yml", ".gitignore", ".gitattributes", "scripts/*.sh")
        trimTrailingWhitespace()
        endWithNewline()
    }
}
