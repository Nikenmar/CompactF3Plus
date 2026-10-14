# Compact F3 Plus

**Compact F3 Plus** is a client-side mod for Minecraft 1.21.1 that replaces the vanilla F3 debug screen with a clean and minimal HUD overlay. It focuses on displaying essential debugging information in a compact format.

One jar runs on **NeoForge**, **Forge** and **Fabric** (Fabric API required; Mod Menu optional).

*(This is an actively maintained fork of the original "Compact F3" by username65735.)*

## Building from Source

```bash
./gradlew build
```

The release jar is `universal/build/libs/compactf3plus-<version>-1.21.1.jar`. The per-loader jars in `neoforge/`, `forge/` and `fabric/` are intermediate build outputs.

Gradle runs on JDK 21 by itself (`gradle/gradle-daemon-jvm.properties`), whatever `JAVA_HOME` points to.

## Project layout

| Module | Contents |
|---|---|
| `common` | All mod logic, compiled against plain Vanilla 1.21.1 (Mojang names) |
| `neoforge` | NeoForge entry point, events, `ModConfigSpec` config |
| `forge` | Forge entry point, `ForgeLayeredDraw` layers, `ForgeConfigSpec` config |
| `fabric` | Fabric entry point, mixins, JSON config, Mod Menu integration |
| `universal` | Merges the three into the release jar |

## Running in development

```bash
./gradlew :neoforge:runClient
./gradlew :forge:runClient
./gradlew :fabric:runClient
```

Add `-PquickPlay="<world name>"` to load straight into a save.

Before a release, `runClientUniversal` on each loader starts the game with the merged universal jar from that module's `run-universal/mods` folder instead of the development classes:

```bash
./gradlew :neoforge:runClientUniversal
./gradlew :forge:runClientUniversal
./gradlew :fabric:runClientUniversal
```
