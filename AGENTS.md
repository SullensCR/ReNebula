# Repository Guidelines

## Project Structure

ReNebula is a Java 25 and Kotlin client-side Fabric mod for Minecraft 26.2. Java sources live in `src/main/java/zip/renebula/client/`, with `ReNebulaEntrypoint` as the Fabric entrypoint. Look in `feature/` for feature logic, `module/` for module definitions, `ui/` for client UI, and `mixins/` for Minecraft hooks. Kotlin Compose adapters and facades live under `src/main/kotlin/`.

`src/main/resources/` holds the Fabric manifest, mixin configuration, and access widener. Shaders, fonts, images, and audio are under `src/main/resources/assets/renebula/`. Tests mirror the Java package tree under `src/test/java/`.

## Build and Run

Run the checked-in Gradle wrapper with JDK 25. Set `JAVA_HOME` to your JDK 25 installation if your shell defaults to an older JVM. Edit dependency versions in `gradle.properties`.

- `./gradlew clean build` compiles the mod, runs checks, and writes the Fabric and sources JARs to `build/libs/`.
- `./gradlew runClient` starts a local Minecraft client through Fabric Loom.
- `./gradlew test` runs the JUnit suite. On Windows, use `gradlew.bat` in place of `./gradlew`.

## Coding Style

Match indentation in the file you edit. Java production sources use both three and four spaces. Kotlin and Java tests use four. Use PascalCase for types, lowerCamelCase for methods and fields, and lowercase package names. Name mixin classes with the `Mixin` prefix and register new ones in `renebula.mixins.json`. The Gradle build configures no dedicated formatter or linter.

## Testing

Use JUnit Jupiter. Name test classes `*Test` and give test methods names that describe the expected behavior. Run one class with `./gradlew test --tests '*MiningRecoveryTest'`. The build enforces no coverage threshold. Check rendering and UI changes in the local client.

## Commits and Pull Requests

Write short imperative subjects that name the affected behavior. History uses both plain subjects such as `Fix SVG icons` and `fix:` prefixes. In the PR, explain what changed and why, list the checks you ran, link any relevant issue, and include screenshots for visible changes.
