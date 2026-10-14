package net.nikenmar.compactf3plus.fabric;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.nikenmar.compactf3plus.config.BoolOption;
import net.nikenmar.compactf3plus.config.HudOptions;
import net.nikenmar.compactf3plus.config.IntOption;
import net.nikenmar.compactf3plus.config.ListOption;
import net.nikenmar.compactf3plus.config.Option;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Fabric has no config system of its own, so the options live in a flat JSON object in
 * {@code config/compactf3plus.json}: one key per option, the same keys as the TOML on
 * NeoForge. The 1.21 Fabric builds wrote this very file with these very keys,
 * so an existing file is picked up unchanged. Options keep their values in memory (the
 * default backend of {@link Option}); this class only reads and writes the file.
 */
final class FabricConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("compactf3plus");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    static void load(Path file) {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (root.isJsonObject())
                    apply(root.getAsJsonObject());
            } catch (IOException | JsonParseException | IllegalStateException e) {
                // A broken file must not stop the game: keep defaults, rewrite it below.
                LOGGER.warn("Could not read {}, using defaults: {}", file, e.toString());
            }
        }
        HudOptions.setSaver(() -> save(file));
        // Writes back the full key set, so options added since the file was written show up.
        save(file);
    }

    // Unknown keys are ignored and wrongly typed values keep their default.
    private static void apply(JsonObject json) {
        for (Option option : HudOptions.all()) {
            JsonElement element = json.get(option.key);
            if (option instanceof ListOption list && element != null && element.isJsonArray()) {
                List<String> values = new ArrayList<>();
                for (JsonElement item : element.getAsJsonArray()) {
                    if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString())
                        values.add(item.getAsString());
                }
                list.set(values);
                continue;
            }
            if (element == null || !element.isJsonPrimitive())
                continue;
            JsonPrimitive value = element.getAsJsonPrimitive();
            if (option instanceof BoolOption bool && value.isBoolean()) {
                bool.set(value.getAsBoolean());
            } else if (option instanceof IntOption integer && value.isNumber()) {
                integer.set(value.getAsInt());
            }
        }
    }

    private static void save(Path file) {
        JsonObject json = new JsonObject();
        for (Option option : HudOptions.all()) {
            if (option instanceof BoolOption bool)
                json.addProperty(bool.key, bool.get());
            else if (option instanceof IntOption integer)
                json.addProperty(integer.key, integer.get());
            else if (option instanceof ListOption list) {
                JsonArray array = new JsonArray();
                list.get().forEach(array::add);
                json.add(list.key, array);
            }
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("Could not write {}: {}", file, e.toString());
        }
    }

    private FabricConfig() {
    }
}
