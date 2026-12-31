# Compact F3 Plus

**Compact F3 Plus** is a client-side mod for Minecraft 26.x that replaces the vanilla F3 debug screen with a clean and minimal HUD overlay. It focuses on displaying essential debugging information in a compact format.

One jar per loader supports **26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1** on **NeoForge** and **Fabric**. Fabric requires Fabric API. Use Fabric Loader 0.20.0 or newer for 26.4 and 26.4.1. Mod Menu is optional.

Version 1.2.6 shows the source mod’s display name next to modded biomes and dimensions, for example `Forest (Biomes O' Plenty)`. When a namespace has no matching mod, the HUD formats it as a readable name, as in `Sandstone Valley (Terralith)`.

*(This is an actively maintained fork of the original "Compact F3" by username65735.)*

## Building from Source

```bash
./gradlew build
```

The release jars:

- NeoForge: `neoforge/build/libs/compactf3plus-<version>-neoforge-26.x.jar`
- Fabric: `fabric/build/libs/compactf3plus-<version>-fabric-26.x.jar`

The wrapper uses Gradle 9.8.0. The daemon and the Java toolchain use JDK 25.

## One jar, several Minecraft versions

Both loaders use Mojang's names on 26.x. The two jars share the same core, compiled against 26.4.1. The `Compat` interface isolates changes in Minecraft itself. Each implementation in `compat/<line>` compiles against its own Minecraft version. The game loads only the matching implementation.

Both loaders changed how they pass frame timing to the HUD in 26.4. Each jar contains two small HUD adapters. The one in `hud/26.3` handles 26.1 through 26.3, and `hud/26.4` handles 26.4 and 26.4.1.

`./gradlew build` proves this for every version listed in `verify_versions` (`gradle.properties`), with one check project per version under `verify/<version>/`:

- **vanilla**: `common` plus the version's compat layer, compiled against that Minecraft, must give byte-identical classes to the shipped ones. Identical bytes mean every call resolves to the same method with the same signature and no inlined constant differs. The mixin targets must exist there too.
- **neoforge** / **fabric**: the loader entry point and the active HUD adapter must also produce the shipped bytecode against that version’s API.

A version that fails a check needs its difference moved into the compat layer before it can be listed.

The build also runs the unit tests in `common/src/test` (GPU name cleaning, frame statistics, the TPS estimate, text formatting, line order); `./gradlew :common:test` runs them alone.

## Project layout

| Module | Contents |
|---|---|
| `common` | All mod logic and the shared mixins, compiled against plain Vanilla (newest supported version) |
| `compat/<line>` | Minecraft compatibility code for 26.1.x, 26.2, 26.3 and 26.4.x |
| `<loader>/hud/<line>` | HUD adapters compiled via `gradle/hud/` |
| `neoforge` | NeoForge entry point, events, `ModConfigSpec` config; builds the NeoForge jar |
| `fabric` | Fabric entry point, JSON config, Mod Menu integration; builds the Fabric jar |
| `buildSrc` | The bytecode and mixin-target checks |
| `verify/<version>/*` | Check projects, generated from `settings.gradle` and `gradle/verify/` |

## Running in development

```bash
./gradlew :neoforge:runClient
./gradlew :fabric:runClient
```

These run on `minecraft_version`. Add `-PquickPlay="<world name>"` to load straight into a save.

Before a release, `runClientRelease` starts the game with the release jar alone, on any listed version:

```bash
./gradlew :verify-26.1-neoforge:runClientRelease
./gradlew :verify-26.2-fabric:runClientRelease
```
