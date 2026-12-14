# AGENTS.md — Vorn-MC/Invsize

Configurable player inventory size for Minecraft 1.20.1, built for Fabric and Forge in Kotlin.

## Organisation-wide instructions

Read [Vorn-MC/.github/AGENTS.md](https://github.com/Vorn-MC/.github/blob/main/AGENTS.md) first. The shared rules apply here, especially:

- English only in code, comments, commit messages and documentation.
- Small, focused commits.
- Push the working branch after every commit so CI runs early.
- Never push directly to `main`; open the pull request early so each push triggers CI.

This file only adds repository-specific details.

## Layout

| Path | Purpose |
| --- | --- |
| `common/` | Kotlin core with no Minecraft imports: config, rules, persistence |
| `shared/` | Java facade, mixins, menus and screens |
| `fabric/`, `forge/` | Loader modules |
| `docs/`, `examples/` | Documentation and sample configurations |

## Build and check

JDK 17 is required.

```bash
./build.sh test     # core unit tests
./build.sh fabric   # Fabric jar
./build.sh forge    # Forge jar
./build.sh all
```

Or with Gradle directly:

```bash
./gradlew -p common test
./gradlew -p fabric build
./gradlew -p forge build
```

CI runs `.github/workflows/build.yml`.

## Build layout exception

`common/`, `fabric/` and `forge/` are separate Gradle builds instead of a root multi-project. The
Fabric Loom and ForgeGradle plugins need different Minecraft toolchains, and the loader builds wire
the shared source sets explicitly. Keep `./build.sh` and the `./gradlew -p <module>` commands; do
not add a root `settings.gradle` unless the unification plan approves the migration.

## Configuration compatibility

The config path is `config/invsize/config.json`. `ConfigPaths.resolve` copies
`config/inventorysize.json` to the new path once and keeps the old file readable. Do not remove the
legacy fallback without a major version.

## Rules

- Keep the client and server configuration contract identical; the server rejects a mismatched client.
- Keep the README version table and loader metadata in sync.
- Do not commit `build/`, `dist/`, `.gradle/` or generated jars.
