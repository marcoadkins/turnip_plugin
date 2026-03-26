# Turnip Step Support — RubyMine Plugin

A RubyMine plugin that provides **CMD-click navigation**, **autocomplete**, and **step definition tooling** for [Turnip](https://github.com/jnicklas/turnip)-style acceptance tests.

Turnip uses Gherkin `.feature` files with step definitions written as `step 'text' do ... end` in Ruby — a pattern the built-in Cucumber plugin doesn't understand. This plugin bridges that gap by teaching the Gherkin plugin how to resolve Turnip steps.

## Features

- **CMD-click (Go to Definition)** — Click any step in a `.feature` file to jump straight to its `step '...' do` definition in Ruby.
- **Autocomplete / IntelliSense** — Get step text suggestions from all known step definitions while typing in `.feature` files.
- **Undefined step warnings** — Steps that don't match any definition are highlighted as errors.
- **Create step definition** — Quick-fix to generate a `step '...' do ... end` skeleton for undefined steps.
- **Turnip placeholder support** — Understands `:placeholder` syntax (`:path`, `:text`, `:whether_to`, `:num`, etc.) and converts them to regex capture groups for matching.
- **Settings panel** — Configure step definition paths and file patterns per-project under *Settings → Tools → Turnip Support*.

## Directory Structure

```
turnip_plugin/
├── build.gradle.kts                        # Gradle build — targets local RubyMine install
├── gradle.properties                       # Plugin version and platform config
├── settings.gradle.kts                     # Gradle project name
├── gradlew / gradlew.bat                   # Gradle wrapper scripts
├── gradle/wrapper/                         # Gradle wrapper jar and properties
├── scripts/
│   └── rebuild.sh                          # Build script (see Scripts below)
├── src/
│   ├── main/
│   │   ├── kotlin/com/github/turnip/
│   │   │   ├── extensions/
│   │   │   │   ├── TurnipCucumberExtension.kt      # Core extension point — wires into the Gherkin plugin
│   │   │   │   └── TurnipStepDefinitionCreator.kt   # Generates step skeletons for undefined steps
│   │   │   ├── model/
│   │   │   │   └── TurnipStepDefinition.kt          # Wraps a step call as an AbstractStepDefinition
│   │   │   ├── settings/
│   │   │   │   ├── TurnipSettingsConfigurable.kt    # Registers the settings panel
│   │   │   │   ├── TurnipSettingsPanel.kt           # Settings UI form
│   │   │   │   └── TurnipSettingsState.kt           # Persistent project-level settings
│   │   │   └── util/
│   │   │       ├── TurnipPatternConverter.kt        # Converts :placeholder patterns to Cucumber regex
│   │   │       └── TurnipStepFinder.kt              # Scans Ruby files for step definitions
│   │   └── resources/META-INF/
│   │       ├── plugin.xml                           # Plugin descriptor and extension registrations
│   │       └── turnip-cucumber-ruby.xml             # Placeholder (unused)
│   └── test/
│       └── kotlin/com/github/turnip/
│           └── TurnipPatternConverterTest.kt        # Unit tests for pattern conversion
└── build/
    └── distributions/
        └── turnip-support-<version>.zip             # Built plugin (after running rebuild)
```

### Key source files

| File | Role |
|---|---|
| `TurnipCucumberExtension` | Implements `CucumberJvmExtensionPoint` — the single hook that gives the Gherkin plugin everything it needs: step discovery, file identification, and the step creator. |
| `TurnipStepFinder` | Walks the Ruby PSI tree looking for `step 'pattern' do` calls, extracting the pattern string (including multi-line concatenations). |
| `TurnipPatternConverter` | Translates Turnip `:placeholder` patterns into Cucumber-compatible regex. Handles known placeholders like `:whether_to` → `(should not\|should\|am not\|am\|is not\|is)` and `:num` → `(\d+)`. |
| `TurnipStepDefinition` | Adapts a found step into `AbstractStepDefinition`, providing the regex and variable names to the Gherkin plugin's reference resolution. |
| `TurnipSettingsState` | Stores configurable paths (`spec/steps` by default) and file patterns (`*_steps.rb`, `placeholders.rb`). |

## Scripts

### `scripts/rebuild.sh`

Builds the plugin ZIP distribution.

```sh
# Clean build (default)
./scripts/rebuild.sh

# Incremental build (faster, skips clean)
./scripts/rebuild.sh --quick
```

The script:
1. Sets `JAVA_HOME` to the JBR bundled with RubyMine
2. Runs the Gradle `buildPlugin` task
3. Prints the path to the output ZIP and install instructions

> **Requires** RubyMine installed at `/Users/macrobook/Applications/RubyMine.app`. Edit `RUBYMINE_APP` at the top of the script if your install path differs.

## Install

### From a built ZIP

1. Build the plugin:
   ```sh
   ./scripts/rebuild.sh
   ```
2. In RubyMine, open **Settings → Plugins → ⚙️ (gear icon) → Install Plugin from Disk...**
3. Select the ZIP file printed by the build script:
   ```
   build/distributions/turnip-support-0.1.0.zip
   ```
4. Click **OK** and **restart RubyMine**.

### Verify it's working

1. Open a project that has Turnip tests (e.g. `~/projects/apollo`).
2. Open a `.feature` file under `spec/acceptance/`.
3. **CMD-click** on any step text (e.g. `I visit "/users/sign_in"`) — it should navigate to the matching `step` definition in `spec/steps/`.
4. Start typing a step after `Given` / `When` / `Then` — autocomplete should suggest existing step definitions.

### Configure step paths

If your step definitions live somewhere other than `spec/steps`, go to **Settings → Tools → Turnip Support** and update:

| Setting | Default | Description |
|---|---|---|
| Step definition paths | `spec/steps` | Comma-separated directories to scan for `*_steps.rb` files |
| Feature file paths | `spec/acceptance` | Where your `.feature` files live |
| Step file patterns | `*_steps.rb` | Glob patterns for step definition files |
| Additional step patterns | `placeholders.rb` | Extra files to include (e.g. custom Turnip placeholder definitions) |

## Development

### Prerequisites

- **RubyMine 2025.1+** (used as the local IntelliJ Platform SDK)
- **Gradle 8.13** (bundled via wrapper — no separate install needed)
- Java 21 is provided by RubyMine's bundled JBR

### Build & run

```sh
# Build the plugin
./scripts/rebuild.sh

# Launch a sandboxed RubyMine instance with the plugin loaded
export JAVA_HOME=/Users/macrobook/Applications/RubyMine.app/Contents/jbr/Contents/Home
./gradlew runIde
```

### Project dependencies

The plugin depends on two bundled RubyMine plugins:

- **gherkin** — Provides Gherkin language support, the `CucumberJvmExtensionPoint` API, `AbstractStepDefinition`, and step reference resolution.
- **org.jetbrains.plugins.ruby** — Provides the Ruby PSI tree (`RCall`, `RExpression`, etc.) used to parse step definition files.

