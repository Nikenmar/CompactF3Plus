package net.nikenmar.compactf3plus.config;

import net.nikenmar.compactf3plus.config.Option.Section;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Every setting of the mod, declared once. Each platform walks {@link #all()} to build its
 * own config file from it (NeoForge a TOML spec, Fabric a JSON file), so keys,
 * defaults, ranges and comments cannot drift apart between loaders.
 * <p>
 * Keys and sections are the ones the single-loader NeoForge builds already wrote, so an
 * existing {@code compactf3plus-client.toml} keeps working unchanged.
 */
public final class HudOptions {
    // Declared before the options: their initialisers append to it.
    private static final List<Option> ALL = new ArrayList<>();

    // ---- HUD lines ----
    public static final BoolOption showFps = bool(Section.SECTIONS, "showFps", true, "Show FPS line");
    public static final BoolOption showOnePercentLow = bool(Section.SECTIONS, "showOnePercentLow", false,
            "Append 1% low FPS to the FPS line");
    // The key predates Flowgen's rename from LSFGMine; configs already store it.
    public static final BoolOption showFlowgen = bool(Section.SECTIONS, "showLsfg", true,
            "Show the frame rate Flowgen puts on screen");
    public static final BoolOption showSystem = bool(Section.SECTIONS, "showSystem", true, "Show RAM line");
    public static final BoolOption showLag = bool(Section.SECTIONS, "showLag", true, "Show Lag (Stutters) line");
    public static final BoolOption showTps = bool(Section.SECTIONS, "showTps", false,
            "Show TPS line");
    public static final BoolOption showGpu = bool(Section.SECTIONS, "showGpu", false,
            "Show the GPU the game is rendering on");
    public static final BoolOption showCpu = bool(Section.SECTIONS, "showCpu", false,
            "Show the CPU model and thread count");
    public static final BoolOption showCoords = bool(Section.SECTIONS, "showCoords", true,
            "Show XYZ coordinates line");
    public static final BoolOption showNetherCoords = bool(Section.SECTIONS, "showNetherCoords", false,
            "Show matching Nether / Overworld coordinates");
    public static final BoolOption showSubchunk = bool(Section.SECTIONS, "showSubchunk", false,
            "Show chunk/slime info line");
    public static final BoolOption showLocalDifficulty = bool(Section.SECTIONS, "showLocalDifficulty", false,
            "Show local difficulty line (singleplayer only)");
    public static final BoolOption showEntities = bool(Section.SECTIONS, "showEntities", false,
            "Show entities count line");
    public static final BoolOption showDroppedItems = bool(Section.SECTIONS, "showDroppedItems", false,
            "Show how many dropped items you can currently see: on screen and not",
            "hidden behind blocks.");
    public static final BoolOption showAllDroppedItems = bool(Section.SECTIONS, "showAllDroppedItems", false,
            "Add the total of dropped items nearby, seen or not: in your render distance in",
            "singleplayer, within the server's entity range in multiplayer.");
    public static final BoolOption showSession = bool(Section.SECTIONS, "showSession", true,
            "Show session time line");
    public static final BoolOption showPing = bool(Section.SECTIONS, "showPing", true, "Show ping line");
    public static final BoolOption showSpeed = bool(Section.SECTIONS, "showSpeed", true, "Show speed section");
    public static final BoolOption showFacing = bool(Section.SECTIONS, "showFacing", true,
            "Show facing direction line");
    public static final BoolOption showPitch = bool(Section.SECTIONS, "showPitch", false,
            "Show head pitch (vertical angle) line");
    public static final BoolOption showTime = bool(Section.SECTIONS, "showTime", true, "Show in-game time line");
    public static final BoolOption showDay = bool(Section.SECTIONS, "showDay", true, "Show in-game day line");
    public static final BoolOption showLight = bool(Section.SECTIONS, "showLight", true, "Show light level line");
    public static final BoolOption showBiome = bool(Section.SECTIONS, "showBiome", true, "Show biome line");
    public static final BoolOption showDimension = bool(Section.SECTIONS, "showDimension", false,
            "Show dimension line");
    public static final BoolOption showDurability = bool(Section.SECTIONS, "showDurability", false,
            "Show durability of damaged held items");
    public static final BoolOption showCropGrowth = bool(Section.SECTIONS, "showCropGrowth", false,
            "Show growth stage of the targeted crop");
    public static final BoolOption showMusicTrack = bool(Section.SECTIONS, "showMusicTrack", false,
            "Show the currently playing music or record");
    public static final BoolOption showTargetBlock = bool(Section.SECTIONS, "showTargetBlock", false,
            "Show the registry id of the targeted block");
    public static final BoolOption showTargetFluid = bool(Section.SECTIONS, "showTargetFluid", false,
            "Show the registry id of the targeted fluid");
    public static final BoolOption showTargetEntity = bool(Section.SECTIONS, "showTargetEntity", false,
            "Show the registry id of the targeted entity");
    public static final BoolOption showTargetProperties = bool(Section.SECTIONS, "showTargetProperties", false,
            "Append blockstate properties to the targeted block line");

    // ---- Look and behaviour ----
    public static final BoolOption colorIndicators = bool(Section.VISUALS, "colorIndicators", false,
            "Color-code FPS, TPS and Lag, and mark light red where mobs can spawn");
    public static final BoolOption textShadow = bool(Section.VISUALS, "textShadow", false,
            "Render text with shadow");
    public static final BoolOption detailedSpeed = bool(Section.VISUALS, "detailedSpeed", false,
            "Show detailed speed information");
    public static final BoolOption replaceF3 = bool(Section.VISUALS, "replaceF3", true,
            "Replace the default F3 debug screen with the Compact F3 Plus overlay");
    public static final BoolOption showGizmo = bool(Section.VISUALS, "showGizmo", false,
            "Show the XYZ axis gizmo when F3 is replaced (only works when replaceF3 is true)");
    public static final BoolOption enabledByDefault = bool(Section.VISUALS, "enabledByDefault", false,
            "Enable the Compact HUD by default when joining a world");
    public static final IntOption backgroundOpacity = integer(Section.VISUALS, "backgroundOpacity", 25, 0, 100,
            "Background opacity percentage (0-100)");

    // ---- Position ----
    // 0 = top-left, 1 = top-right, 2 = bottom-left, 3 = bottom-right.
    public static final int ANCHOR_COUNT = 4;
    public static final int MAX_HUD_OFFSET = 200;
    public static final IntOption hudAnchor = integer(Section.POSITION, "hudAnchor", 0, 0, ANCHOR_COUNT - 1,
            "Screen corner the HUD is anchored to: 0 = top-left, 1 = top-right,", "2 = bottom-left, 3 = bottom-right");
    public static final IntOption hudOffsetX = integer(Section.POSITION, "hudOffsetX", 6, 0, MAX_HUD_OFFSET,
            "Horizontal gap between the HUD box and the anchored corner, in pixels");
    public static final IntOption hudOffsetY = integer(Section.POSITION, "hudOffsetY", 6, 0, MAX_HUD_OFFSET,
            "Vertical gap between the HUD box and the anchored corner, in pixels");

    // ---- Line order ----
    public static final ListOption lineOrder = list(Section.ORDER, "lineOrder", List.of(),
            "Top-to-bottom order of the HUD lines, as set in the Order tab. Empty means the",
            "default order; a line missing from the list keeps its default place.");

    private static Runnable saver = () -> {
    };

    /** All options in file order, grouped by section. */
    public static List<Option> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** Set by the platform: how to write the current values to disk. */
    public static void setSaver(Runnable saver) {
        HudOptions.saver = saver;
    }

    public static void save() {
        saver.run();
    }

    public static void resetToDefaults() {
        for (Option option : ALL)
            option.resetToDefault();
        save();
    }

    private static BoolOption bool(Section section, String key, boolean defaultValue, String... comment) {
        BoolOption option = new BoolOption(section, key, defaultValue, comment);
        ALL.add(option);
        return option;
    }

    private static ListOption list(Section section, String key, List<String> defaultValue, String... comment) {
        ListOption option = new ListOption(section, key, defaultValue, comment);
        ALL.add(option);
        return option;
    }

    private static IntOption integer(Section section, String key, int defaultValue, int min, int max,
            String... comment) {
        IntOption option = new IntOption(section, key, defaultValue, min, max, comment);
        ALL.add(option);
        return option;
    }

    private HudOptions() {
    }
}
