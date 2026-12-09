package net.nikenmar.compactf3plus.hud;

import net.minecraft.Util;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.nikenmar.compactf3plus.CompactF3Plus;

import java.util.HashMap;
import java.util.Map;

/**
 * Readable names for biome and dimension ids: {@code minecraft:dark_forest} becomes
 * "Dark Forest" (in the game's language), and anything outside the minecraft namespace
 * names its source in brackets, because two mods can both have a "Forest": the mod's own
 * name, "Forest (Biomes O' Plenty)", or for a datapack the title-cased namespace,
 * "Sandstone Valley (Terralith)". Vanilla F3 still shows the raw ids.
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
            String namespace = key.getNamespace();
            String modName = "minecraft".equals(namespace) ? null : CompactF3Plus.platform().modName(namespace);
            return format(namespace, key.getPath(), translated, modName);
        });
    }

    /**
     * The translated name, or the title-cased path. Outside the minecraft namespace it is
     * followed by the name of the mod whose id is the namespace, or, for a datapack or a mod
     * that declares no name of its own, by the title-cased namespace.
     */
    static String format(String namespace, String path, String translated, String modName) {
        String name = translated != null && !translated.isBlank() ? translated.trim() : titleCase(path);
        if ("minecraft".equals(namespace))
            return name;
        // A mod without a declared name reports its id as the name.
        boolean named = modName != null && !modName.isBlank() && !modName.trim().equals(namespace);
        return name + " (" + (named ? modName.trim() : titleCase(namespace)) + ")";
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
