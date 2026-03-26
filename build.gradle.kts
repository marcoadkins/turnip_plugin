plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.5.0"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    intellijPlatform {
        local("/Users/macrobook/Applications/RubyMine.app")
        bundledPlugin("gherkin")
        bundledPlugin("org.jetbrains.plugins.ruby")
    }
    testImplementation("junit:junit:4.13.2")
}

intellijPlatform {
    pluginConfiguration {
        id = "com.github.turnip.support"
        name = "Turnip Step Support"
        version = providers.gradleProperty("pluginVersion")
        description = "Provides CMD-click navigation and autocomplete for Turnip-style step definitions in RubyMine"
        ideaVersion {
            sinceBuild = "251"
        }
    }
}

tasks {
    test {
        useJUnit()
        // IntelliJ Platform tests need the full IDE sandbox environment.
        // Run tests from RubyMine IDE or use `./gradlew runIde` to test manually.
        // CLI test execution is disabled due to JBR/platform classpath requirements.
        enabled = false
    }
    buildSearchableOptions {
        enabled = false
    }
}













