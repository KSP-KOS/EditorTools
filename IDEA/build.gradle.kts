import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.GenerateLexerTask
import org.jetbrains.intellij.platform.gradle.tasks.GenerateParserTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.intellijPlattform)
    alias(libs.plugins.kotlin)
    alias(libs.plugins.grammarkit)
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

// Java target version
java {
    sourceCompatibility = JavaVersion.VERSION_25
}

sourceSets {
    main {
        java.srcDir("src/gen")
    }
}

kotlin {
    java {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_25
            freeCompilerArgs = listOf("-Xjvm-default=all")
        }
        sourceCompatibility = JavaVersion.VERSION_25
        targetCompatibility = JavaVersion.VERSION_25
    }
}

dependencies {
    intellijPlatform {
        intellijIdea("2026.3.1")

        testFramework(TestFrameworkType.Platform)
    }

    // From Kotlin documentation
    implementation(libs.kotlin.stdlib)
    // just in case, version number specified in buildscript is used by default
    implementation(libs.kotlin.reflect)

    // IntelliJ test framework needs junit 4.
    testImplementation(libs.junit4)
    testRuntimeOnly(libs.junit.vintage.engine)

    // Use junit 5.
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

// Configure Gradle IntelliJ Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-gradle-intellij-plugin.html
intellijPlatform {
    pluginConfiguration {
        // ...

        version = "1.4.0.5"

        ideaVersion {
            sinceBuild = "263"
            untilBuild = provider { null }
        }
    }
}

project(":") {
    val generateLexer =
        tasks.register<GenerateLexerTask>("generateMyLexer", fun GenerateLexerTask.() {
            sourceFile.set(file("src/main/grammar/KerboScript.flex"))
            targetRootOutputDir.set(file("src/gen/ksp/kos/ideaplugin/parser"))
            purgeOldFiles.set(true)
        })

    val generateParser = tasks.register<GenerateParserTask>("generateMyParser", fun GenerateParserTask.() {
        sourceFile.set(file("src/main/grammar/KerboScript.bnf"))
        targetRootOutputDir.set(file("src/gen"))
        pathToParser.set("/ksp/kos/ideaplugin/parser/KerboScriptParser.java")
        pathToPsiRoot.set("/ksp/kos/ideaplugin/psi")
        purgeOldFiles.set(true)
    })

    tasks {
        withType<KotlinCompile> {
            dependsOn(generateLexer, generateParser)
        }

        // Set the compatibility versions to 25
        withType<JavaCompile> {
            sourceCompatibility = "25"
            targetCompatibility = "25"
        }

        publishPlugin {
            token.set(System.getenv("KerboScript_intellijPublishToken"))
        }
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("skipped", "failed")
    }
}

allprojects {
    gradle.projectsEvaluated {
        tasks.withType<JavaCompile> {
            options.compilerArgs.add("-Xlint:all")
            options.compilerArgs.add("-Xlint:-serial")
        }
    }
}