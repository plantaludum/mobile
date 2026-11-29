# generator-plantaludum

Yeoman generator to scaffold KMP features and MVI screens under
`shared/src/commonMain/kotlin/org/plantaludum/mobileapp/features/`.

## Setup (once)

```sh
cd dev/generator
npm install
npm link
```

## Usage

Run from the **repo root** (paths are resolved relative to the cwd):

```sh
# Feature: creates di/<Name>Module.kt
yo plantaludum:feature onboarding

# Screen: creates presentation/<screen>/<Name>{State,Action,ViewModel,Screen}.kt
yo plantaludum:screen onboarding welcome
```

Args are optional — omit them to be prompted. kebab-case names are kept as the
folder name and backtick-escaped in the Kotlin package (like `debug-profile`).

After generating, wire up the Koin registrations the CLI reminds you about
(`<name>Module` in `core/di/Modules.kt`, `viewModelOf(::<Name>ViewModel)`).
