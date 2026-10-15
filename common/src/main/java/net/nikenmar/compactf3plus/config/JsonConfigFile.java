package net.nikenmar.compactf3plus.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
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
 * The options as a flat JSON object, one key per option: {@code config/compactf3plus.json}.
 * Fabric keeps its settings in it. Up to 1.1.6 the 26.x builds kept them there on NeoForge
 * too, which is why NeoForge reads it once, to carry those settings over into its TOML.
 */
public final class JsonConfigFile {
    private static final Logger LOGGER = LoggerFactory.getLogger("compactf3plus");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /**
     * Sets every option the file has a valid value for. Unknown keys are ignored and wrongly
     * typed values keep the current one. Returns false if the file is missing or unreadable.
     */
    public static boolean read(Path file) {
        if (!Files.exists(file))
            return false;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject())
                return false;
            apply(root.getAsJsonObject());
            return true;
        } catch (IOException | JsonParseException | IllegalStateException e) {
            // A broken file must not stop the game.
            LOGGER.warn("Could not read {}, keeping the current settings: {}", file, e.toString());
            return false;
        }
    }

    public static void write(Path file) {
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

    private JsonConfigFile() {
    }
}
