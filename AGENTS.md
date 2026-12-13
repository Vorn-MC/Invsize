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

## Rules

- Keep the client and server configuration contract identical; the server rejects a mismatched client.
- Keep the README version table and loader metadata in sync.
- Do not commit `build/`, `dist/`, `.gradle/` or generated jars.
