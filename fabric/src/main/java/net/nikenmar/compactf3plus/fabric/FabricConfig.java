package net.nikenmar.compactf3plus.fabric;

import net.nikenmar.compactf3plus.config.HudOptions;
import net.nikenmar.compactf3plus.config.JsonConfigFile;
import net.nikenmar.compactf3plus.config.Option;

import java.nio.file.Path;

/**
 * Fabric has no config system of its own, so the options live in
 * {@code config/compactf3plus.json} ({@link JsonConfigFile}): one key per option, the same
 * keys as the TOML on NeoForge. Every earlier Fabric build, 26.x 1.1.6 included, wrote this
 * very file with these very keys, so an existing file is picked up unchanged. Options keep
 * their values in memory (the default backend of {@link Option}).
 */
final class FabricConfig {

    static void load(Path file) {
        JsonConfigFile.read(file);
        HudOptions.setSaver(() -> JsonConfigFile.write(file));
        // Writes back the full key set, so options added since the file was written show up.
        JsonConfigFile.write(file);
    }

    private FabricConfig() {
    }
}
