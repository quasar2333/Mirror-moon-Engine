# Repository Guidelines

## Project Structure & Module Organization

Mirror Moon Engine targets Minecraft 1.20.1, Forge 47.4.10, and Java 17. Java sources live under `src/main/java/com/ultimate_kevin/mirror_moon_engine/`. Camera and input helpers are in `client/`, configuration in `config/`, and Minecraft hooks in `mixin/`. The RPG system separates `rpg/model/`, `rpg/runtime/`, `rpg/network/`, and `rpg/client/`.

Resources live in `src/main/resources/`: client textures, shaders, and animation packages under `assets/mirror_moon_engine/`; server definitions under `data/mirror_moon_engine/rpg/`. Unit tests are in `src/test/java/`. `examples/workshop/` contains importable packages, `scripts/` contains asset generators and validation tools, and `doc/` contains authoring and regression guides.

## Build, Test, and Development Commands

Set `JAVA_HOME` to JDK 17 and use the Gradle wrapper; Windows uses `gradlew.bat`.

- `./gradlew test build`: run unit tests and build the reobfuscated release JAR in `build/libs/`.
- `./gradlew runClient`: launch the development client using `run-forge/`.
- `./gradlew runGameTestServer`: run baseline Forge integration tests in `run-gametest/`.
- `./gradlew runGameTestServer -PrpgCustomerTests`: run customer regression tests in a separate world.

See `doc/TESTING.md` for recipe partitions and production validation. Distribute `mirror_moon_engine-<version>.jar`; sources and validation fixtures are separate artifacts.

## Coding Style & Naming Conventions

Use UTF-8, four-space indentation, and Java 17 features. Match surrounding style without reformatting unrelated code. Use `PascalCase` classes, `camelCase` members, `UPPER_SNAKE_CASE` constants, and lowercase underscore-separated resource identifiers. No formatter or lint plugin is configured; check whitespace with `git diff --check`.

Keep gameplay decisions server-authoritative and rendering client-side. Preserve packet identifiers and saved-data compatibility; coordinate client/server protocol changes.

## Testing Guidelines

Use JUnit Jupiter 5 for isolated logic; name classes `*Test` and methods after observable behavior. Use Forge GameTests for world, movement, damage, persistence, and permission checks. No numeric coverage threshold is configured. Add regression checks for changed behavior, and manually verify UI, animations, and input in the client. Use disposable worlds; preserve player saves and drafts.

## Commit & Pull Request Guidelines

History uses `feat:` and `fix:` prefixes with concise descriptions, commonly in Chinese. Explain the affected behavior. PRs should describe the change, link relevant issues, report validation, and include screenshots or video for visual changes. Document protocol or migration requirements. Keep generated builds, caches, credentials, and local worlds out of commits; record asset provenance in `doc/ART_CREDITS.md`.
