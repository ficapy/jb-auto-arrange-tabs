import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
}

group = "io.github.autoarrangetabs"
version = "0.1.0"

dependencies {
    intellijPlatform {
        intellijIdea("2025.2.6.2")
        testFramework(TestFrameworkType.Platform)
    }

    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}

kotlin {
    jvmToolchain(21)

    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

intellijPlatform {
    pluginConfiguration {
        name = "Auto Arrange Tabs"
        version = project.version.toString()

        ideaVersion {
            sinceBuild = "252"
        }

        vendor {
            name = "Auto Arrange Tabs Contributors"
        }
    }
}

tasks {
    test {
        useJUnit()
    }
}
