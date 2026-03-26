# Agent Instructions — Turnip Step Support Plugin

> Trust these instructions. Only search the codebase if information here is incomplete or found to be incorrect.

## Project Summary

This is a **JetBrains IntelliJ Platform plugin** (targeting **RubyMine**) written in **Kotlin**. It provides CMD-click navigation, autocomplete, and step definition tooling for [Turnip](https://github.com/jnicklas/turnip)-style Gherkin step definitions (`step 'text' do ... end` in Ruby). The plugin hooks into the bundled Gherkin/Cucumber plugin via the `CucumberJvmExtensionPoint` extension point.

- **Size:** ~850 lines of Kotlin across 9 source files (8 main + 1 test).
- **Language:** Kotlin (JVM toolchain 21)
- **Build system:** Gradle 8.13 (wrapper included) with the `org.jetbrains.intellij.platform` plugin v2.5.0
- **Target IDE:** RubyMine 2025.1+ (local installation used as the platform SDK)

## Build — CRITICAL Prerequisites

**Always set `JAVA_HOME` before running any Gradle command.** The build uses JBR (JetBrains Runtime) bundled with RubyMine. Without it, the build fails immediately.

```sh
export JAVA_HOME="/Users/macrobook/Applications/RubyMine.app/Contents/jbr/Contents/Home"
```

The `build.gradle.kts` references a local RubyMine install at `/Users/macrobook/Applications/RubyMine.app`. This path is hardcoded in the `intellijPlatform { local(...) }` dependency block. If RubyMine is not at that path, the build will fail.

## Build Commands

Always run from the project root (`/Users/macrobook/projects/turnip_plugin`).

| Purpose | Command | Time |
|---|---|---|
| **Compile only** (fastest validation) | `export JAVA_HOME="/Users/macrobook/Applications/RubyMine.app/Contents/jbr/Contents/Home" && ./gradlew compileKotlin` | ~3s |
| **Full clean build + plugin ZIP** | `export JAVA_HOME="/Users/macrobook/Applications/RubyMine.app/Contents/jbr/Contents/Home" && ./gradlew clean buildPlugin` | ~5s |
| **Incremental build + plugin ZIP** | `export JAVA_HOME="/Users/macrobook/Applications/RubyMine.app/Contents/jbr/Contents/Home" && ./gradlew buildPlugin` | ~3s |
| **Launch sandboxed RubyMine** | `export JAVA_HOME="/Users/macrobook/Applications/RubyMine.app/Contents/jbr/Contents/Home" && ./gradlew runIde` | Interactive |

**After any code change, always run `./gradlew compileKotlin` (with JAVA_HOME set) to verify the change compiles.**

There is also a convenience script: `./scripts/rebuild.sh` (clean build) or `./scripts/rebuild.sh --quick` (incremental). It sets JAVA_HOME automatically.

## Tests

**Tests are disabled** in `build.gradle.kts` (`tasks { test { enabled = false } }`). Running `./gradlew test` will SKIP the test task — it will not execute any tests. This is intentional: IntelliJ Platform tests require the full IDE sandbox environment and cannot run via CLI.

There is one test file: `src/test/kotlin/com/github/turnip/TurnipPatternConverterTest.kt` (JUnit 4). It tests the `TurnipPatternConverter` utility. These tests can only be run from inside the RubyMine IDE.

## CI / Validation

There are **no GitHub Actions workflows, CI pipelines, linting configs, or editorconfig files** in this repository. The only validation is that the code compiles and the plugin builds successfully.

**Validation checklist after making changes:**
1. `export JAVA_HOME="..." && ./gradlew compileKotlin` — must succeed with no errors
2. `export JAVA_HOME="..." && ./gradlew buildPlugin` — must produce `build/distributions/turnip-support-0.1.0.zip`

## Known Issues

- `./gradlew verifyPlugin` **fails** — the plugin verification IDE is not configured. Do not use this task.
- `./gradlew verifyPluginProjectConfiguration` warns that `since-build='251'` is lower than the target platform major version. This is a known non-blocking warning.
- `buildSearchableOptions` is explicitly disabled in build.gradle.kts (the plugin has no custom searchable settings).

## Project Layout

```
turnip_plugin/
├── build.gradle.kts                 # Gradle build config (dependencies, plugin config, task overrides)
├── gradle.properties                # Plugin version (0.1.0), group, platform config
├── settings.gradle.kts              # Project name: "turnip-support"
├── gradlew / gradlew.bat            # Gradle wrapper (v8.13)
├── gradle/wrapper/                  # Wrapper jar + properties
├── scripts/rebuild.sh               # Convenience build script (sets JAVA_HOME, runs buildPlugin)
├── intellij.ruby.cucumber.xml       # Reference file showing RubyMine's built-in Cucumber plugin XML (not part of this plugin)
├── src/main/kotlin/com/github/turnip/
│   ├── extensions/
│   │   ├── TurnipCucumberExtension.kt       # CORE: Implements CucumberJvmExtensionPoint (step loading, file detection, creator)
│   │   └── TurnipStepDefinitionCreator.kt   # Generates step definition skeletons for quick-fix
│   ├── model/
│   │   └── TurnipStepDefinition.kt          # Wraps a step as AbstractStepDefinition (provides regex + variable names)
│   ├── settings/
│   │   ├── TurnipSettingsConfigurable.kt    # Registers settings panel under Tools
│   │   ├── TurnipSettingsPanel.kt           # Settings UI form (step paths, file patterns)
│   │   └── TurnipSettingsState.kt           # PersistentStateComponent for project-level settings
│   └── util/
│       ├── TurnipPatternConverter.kt        # Converts Turnip :placeholder patterns → Cucumber regex
│       └── TurnipStepFinder.kt              # Scans Ruby PSI tree for `step 'text' do` calls
├── src/main/resources/META-INF/
│   ├── plugin.xml                           # Plugin descriptor: extensions, dependencies, service registration
│   └── turnip-cucumber-ruby.xml             # Empty placeholder file (unused)
└── src/test/kotlin/com/github/turnip/
    └── TurnipPatternConverterTest.kt        # JUnit 4 tests for TurnipPatternConverter
```

## Architecture

The plugin has a single entry point: `TurnipCucumberExtension` registered in `plugin.xml` as a `cucumberJvmExtensionPoint`. This class delegates to:
- **`TurnipStepFinder`** — finds Ruby files matching configured paths/patterns, walks Ruby PSI trees for `step` calls with `do...end` blocks.
- **`TurnipPatternConverter`** — converts Turnip `:placeholder` syntax to Cucumber-compatible regex.
- **`TurnipStepDefinition`** — adapts found steps into `AbstractStepDefinition` objects.
- **`TurnipStepDefinitionCreator`** — creates new step definition skeletons.
- **Settings** (`TurnipSettingsState`, `TurnipSettingsConfigurable`, `TurnipSettingsPanel`) — project-level configuration for step paths and file patterns.

**Plugin dependencies** (declared in `plugin.xml`): `com.intellij.modules.platform`, `gherkin`, `org.jetbrains.plugins.ruby`.

## Key Conventions

- All source code is under `src/main/kotlin/com/github/turnip/` with package `com.github.turnip.*`.
- Plugin metadata and extension registrations go in `src/main/resources/META-INF/plugin.xml`.
- When adding new extension points or services, register them in `plugin.xml`.
- The project uses JUnit 4 (not JUnit 5) for tests.
- Plugin version is defined in `gradle.properties` as `pluginVersion=0.1.0`.
- Default step definition paths are `spec/steps`; default file patterns are `*_steps.rb` and `placeholders.rb`.

## Files in Repo Root

`build.gradle.kts`, `gradle.properties`, `settings.gradle.kts`, `gradlew`, `gradlew.bat`, `README.md`, `AGENTS.md`, `intellij.ruby.cucumber.xml`, `scripts/`, `src/`, `gradle/`, `build/`

