# Compact F3 Plus

**Compact F3 Plus** is a client-side mod for Minecraft 1.21.1 that replaces the vanilla F3 debug screen with a clean and minimal HUD overlay. It focuses on displaying essential debugging information in a compact format.

Available for **NeoForge** and **Fabric**, one jar each (Fabric needs Fabric API; Mod Menu optional).

*(This is an actively maintained fork of the original "Compact F3" by username65735.)*

## Building from Source

```bash
./gradlew build
```

The release jars:

- NeoForge: `neoforge/build/libs/compactf3plus-<version>-neoforge-1.21.1.jar`
- Fabric: `fabric/build/libs/compactf3plus-<version>-fabric-1.21.1.jar`

The build also runs the unit tests in `common/src/test` (GPU name cleaning, frame statistics, the TPS estimate, text formatting, line order); `./gradlew :common:test` runs them alone.

Gradle runs on JDK 21 by itself (`gradle/gradle-daemon-jvm.properties`), whatever `JAVA_HOME` points to.

## Project layout

| Module | Contents |
|---|---|
| `common` | All mod logic, compiled against plain Vanilla 1.21.1 (Mojang names) |
| `neoforge` | NeoForge entry point, events, `ModConfigSpec` config; builds the NeoForge jar |
| `fabric` | Fabric entry point, mixins, JSON config, Mod Menu integration; builds the Fabric jar |

## Running in development

```bash
./gradlew :neoforge:runClient
./gradlew :fabric:runClient
```

Add `-PquickPlay="<world name>"` to load straight into a save.

Before a release, `runClientRelease` on each loader starts the game with that loader's release jar, from the module's `run-release` folder, instead of the development classes:

```bash
./gradlew :neoforge:runClientRelease
./gradlew :fabric:runClientRelease
```
