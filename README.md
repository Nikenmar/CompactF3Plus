# Compact F3 Plus

**Compact F3 Plus** is a client-side mod for Minecraft 26.x that replaces the vanilla F3 debug screen with a clean and minimal HUD overlay. It focuses on displaying essential debugging information in a compact format.

One jar per loader runs on every supported version: **26.1, 26.1.1, 26.1.2, 26.2 and 26.3**, on **NeoForge** and **Fabric** (Fabric needs Fabric API; Mod Menu optional).

*(This is an actively maintained fork of the original "Compact F3" by username65735.)*

## Building from Source

```bash
./gradlew build
```

The release jars:

- NeoForge: `neoforge/build/libs/compactf3plus-<version>-neoforge-26.x.jar`
- Fabric: `fabric/build/libs/compactf3plus-<version>-fabric-26.x.jar`

Gradle runs on JDK 25 by itself (`gradle/gradle-daemon-jvm.properties`), whatever `JAVA_HOME` points to.

## One jar, several Minecraft versions

26.x ships with Mojang's names on both loaders, so the code is compiled once, against the newest supported version, and the same class files go into both jars. What differs between versions (a renamed method, a moved class, a key code that changed its value) sits behind the `Compat` interface in `common`, with one implementation per version line in `compat/<line>`, each compiled against its own Minecraft. Only the one matching the running game is loaded.

`./gradlew build` proves this for every version listed in `verify_versions` (`gradle.properties`), with one check project per version under `verify/<version>/`:

- **vanilla**: `common` plus the version's compat layer, compiled against that Minecraft, must give byte-identical classes to the shipped ones. Identical bytes mean every call resolves to the same method with the same signature and no inlined constant differs. The mixin targets must exist there too.
- **neoforge** / **fabric**: the loader glue, compiled against that version's NeoForge or Fabric API, must also give the shipped bytecode.

A version that fails a check needs its difference moved into the compat layer before it can be listed.

The build also runs the unit tests in `common/src/test` (GPU name cleaning, frame statistics, the TPS estimate, text formatting, line order); `./gradlew :common:test` runs them alone.

## Project layout

| Module | Contents |
|---|---|
| `common` | All mod logic and the shared mixins, compiled against plain Vanilla (newest supported version) |
| `compat/<line>` | What differs on 26.1.x, 26.2.x or 26.3.x, compiled against that version |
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
