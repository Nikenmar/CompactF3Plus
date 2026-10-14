package net.nikenmar.compactf3plus.hud;

import net.minecraft.Util;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Readable names for biome and dimension ids: {@code minecraft:dark_forest} becomes
 * "Dark Forest" (in the game's language), and anything outside the minecraft namespace
 * keeps its namespace in brackets, "Forest (biomesoplenty)", because two mods can both
 * have a "Forest". Vanilla F3 still shows the raw ids.
 * <p>
 * Names are looked up once per id and kept until the language changes.
 */
final class DisplayNames {
    private static final Map<ResourceLocation, String> BIOMES = new HashMap<>();
    private static final Map<ResourceLocation, String> DIMENSIONS = new HashMap<>();
    // Switching the language (or reloading resources) installs a new Language instance.
    private static Language cachedFor;

    static String biome(ResourceLocation id) {
        return lookup(BIOMES, "biome", id);
    }

    // Vanilla has no translations for its dimensions; mods sometimes add
    // "dimension.<namespace>.<path>", and otherwise the id is title-cased.
    static String dimension(ResourceLocation id) {
        return lookup(DIMENSIONS, "dimension", id);
    }

    private static String lookup(Map<ResourceLocation, String> cache, String kind, ResourceLocation id) {
        Language language = Language.getInstance();
        if (language != cachedFor) {
            BIOMES.clear();
            DIMENSIONS.clear();
            cachedFor = language;
        }
        return cache.computeIfAbsent(id, key -> {
            String translationKey = Util.makeDescriptionId(kind, key);
            String translated = language.has(translationKey) ? language.getOrDefault(translationKey) : null;
            return format(key.getNamespace(), key.getPath(), translated);
        });
    }

    /** The translated name, or the title-cased path, plus the namespace unless it is minecraft. */
    static String format(String namespace, String path, String translated) {
        String name = translated != null && !translated.isBlank() ? translated.trim() : titleCase(path);
        return "minecraft".equals(namespace) ? name : name + " (" + namespace + ")";
    }

    // "dark_forest" -> "Dark Forest"; "cave/andesite_caves" -> "Andesite Caves".
    static String titleCase(String path) {
        String last = path.substring(path.lastIndexOf('/') + 1);
        StringBuilder name = new StringBuilder(last.length());
        for (String word : last.split("_")) {
            if (word.isEmpty())
                continue;
            if (!name.isEmpty())
                name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
        }
        return name.isEmpty() ? path : name.toString();
    }

    private DisplayNames() {
    }
}
