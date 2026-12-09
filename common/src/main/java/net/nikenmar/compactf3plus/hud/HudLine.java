package net.nikenmar.compactf3plus.hud;

import net.nikenmar.compactf3plus.FlowgenBridge;
import net.nikenmar.compactf3plus.config.HudOptions;

import java.util.StringJoiner;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * The HUD's lines as the player arranges them, in their default order. One entry per line
 * the HUD can show; a toggle that only adds to another line (1% low, All Nearby, Block
 * States, Detailed speed) is part of that line, and the lines that already join several
 * readings with "|" (RAM | Lag | TPS, Play Time | Ping, Time | Day) move as one.
 * <p>
 * The ids are what the config file stores, so they never change once released.
 */
public enum HudLine {
    FPS("fps", () -> HudOptions.showFps.get(), PerformanceLines::fps),
    // The id predates Flowgen's rename from LSFGMine.
    FLOWGEN("lsfg", () -> HudOptions.showFlowgen.get() && FlowgenBridge.isInstalled(), PerformanceLines::flowgen),
    SYSTEM("system", () -> HudOptions.showSystem.get() || HudOptions.showLag.get() || HudOptions.showTps.get(),
            PerformanceLines::system),
    GPU("gpu", () -> HudOptions.showGpu.get(), PerformanceLines::gpu),
    CPU("cpu", () -> HudOptions.showCpu.get(), PerformanceLines::cpu),
    COORDS("coords", () -> HudOptions.showCoords.get(), WorldLines::coords),
    NETHER_COORDS("nether_coords", () -> HudOptions.showNetherCoords.get(), WorldLines::netherCoords),
    CHUNK("chunk", () -> HudOptions.showSubchunk.get(), WorldLines::chunk),
    LOCAL_DIFFICULTY("local_difficulty", () -> HudOptions.showLocalDifficulty.get(), WorldLines::localDifficulty),
    ENTITIES("entities", () -> HudOptions.showEntities.get(), WorldLines::entities),
    DROPPED_ITEMS("dropped_items", () -> HudOptions.showDroppedItems.get(), WorldLines::droppedItems),
    SESSION("session", () -> HudOptions.showSession.get() || HudOptions.showPing.get(), PlayerLines::session),
    SPEED("speed", () -> HudOptions.showSpeed.get(), PlayerLines::speed),
    FACING("facing", () -> HudOptions.showFacing.get(), PlayerLines::facing),
    PITCH("pitch", () -> HudOptions.showPitch.get(), PlayerLines::pitch),
    TIME("time", () -> HudOptions.showTime.get() || HudOptions.showDay.get(), WorldLines::time),
    LIGHT("light", () -> HudOptions.showLight.get(), WorldLines::light),
    BIOME("biome", () -> HudOptions.showBiome.get(), WorldLines::biome),
    DIMENSION("dimension", () -> HudOptions.showDimension.get(), WorldLines::dimension),
    MUSIC("music", () -> HudOptions.showMusicTrack.get(), PlayerLines::music),
    DURABILITY("durability", () -> HudOptions.showDurability.get(), PlayerLines::durability),
    CROP_GROWTH("crop_growth", () -> HudOptions.showCropGrowth.get(), TargetLines::cropGrowth),
    TARGET_BLOCK("target_block", () -> HudOptions.showTargetBlock.get(), TargetLines::block),
    TARGET_FLUID("target_fluid", () -> HudOptions.showTargetFluid.get(), TargetLines::fluid),
    TARGET_ENTITY("target_entity", () -> HudOptions.showTargetEntity.get(), TargetLines::entity);

    public final String id;
    private final BooleanSupplier enabled;
    final Consumer<HudFrame> builder;

    HudLine(String id, BooleanSupplier enabled, Consumer<HudFrame> builder) {
        this.id = id;
        this.enabled = enabled;
        this.builder = builder;
    }

    /** Whether the line is switched on (it may still be empty, e.g. Block with nothing targeted). */
    public boolean isEnabled() {
        return enabled.getAsBoolean();
    }

    /** The name in the Order tab: the toggles' names, only the ones that are on for joined lines. */
    public String label() {
        return switch (this) {
            case FPS -> "FPS";
            case FLOWGEN -> "Flowgen frames";
            case SYSTEM -> joined(HudOptions.showSystem.get() ? "RAM" : null,
                    HudOptions.showLag.get() ? "Lag" : null, HudOptions.showTps.get() ? "TPS" : null);
            case GPU -> "GPU";
            case CPU -> "CPU";
            case COORDS -> "Coordinates";
            case NETHER_COORDS -> "Nether Coords";
            case CHUNK -> "Chunk / Slime";
            case LOCAL_DIFFICULTY -> "Local Difficulty";
            case ENTITIES -> "Entities";
            case DROPPED_ITEMS -> "Dropped Items";
            case SESSION -> joined(HudOptions.showSession.get() ? "Play Time" : null,
                    HudOptions.showPing.get() ? "Ping" : null);
            case SPEED -> "Speed";
            case FACING -> "Facing";
            case PITCH -> "Pitch";
            case TIME -> joined(HudOptions.showTime.get() ? "Time" : null, HudOptions.showDay.get() ? "Day" : null);
            case LIGHT -> "Light";
            case BIOME -> "Biome";
            case DIMENSION -> "Dimension";
            case MUSIC -> "Music";
            case DURABILITY -> "Durability";
            case CROP_GROWTH -> "Crop Growth";
            case TARGET_BLOCK -> "Looking At: Block";
            case TARGET_FLUID -> "Looking At: Fluid";
            case TARGET_ENTITY -> "Looking At: Entity";
        };
    }

    // The parts that are on, as the HUD line joins them.
    private static String joined(String... parts) {
        StringJoiner label = new StringJoiner(" | ");
        for (String part : parts) {
            if (part != null)
                label.add(part);
        }
        return label.toString();
    }
}
