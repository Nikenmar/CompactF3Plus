package net.nikenmar.compactf3plus.hud;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.nikenmar.compactf3plus.compat.Compat;
import net.nikenmar.compactf3plus.config.HudOptions;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Coordinates, chunk, difficulty, entities, time, light, biome and dimension. */
final class WorldLines {
    // LevelRenderer#getEntityStatistics: "E: <rendered>/<total>, SD: <distance>".
    private static final Pattern ENTITY_STATS = Pattern.compile("E: (\\d+)/(\\d+)");

    static void coords(HudFrame f) {
        if (!HudOptions.showCoords.get())
            return;
        f.lines.add("XYZ: " + Fmt.round1(f.player.getX()) + ", " + Fmt.round1(f.player.getY()) + ", "
                + Fmt.round1(f.player.getZ()));
    }

    // Portal math: the Nether is 1/8 scale horizontally (vanilla dimension types; modded
    // dimensions get no line). Block coordinates, because a portal is placed by those.
    static void netherCoords(HudFrame f) {
        if (!HudOptions.showNetherCoords.get())
            return;
        ResourceKey<Level> dimension = f.level.dimension();
        if (Level.OVERWORLD.equals(dimension)) {
            f.lines.add("Nether: " + Mth.floor(f.player.getX() / 8.0) + ", " + Mth.floor(f.player.getZ() / 8.0));
        } else if (Level.NETHER.equals(dimension)) {
            f.lines.add("Overworld: " + Mth.floor(f.player.getX() * 8.0) + ", " + Mth.floor(f.player.getZ() * 8.0));
        }
    }

    static void chunk(HudFrame f) {
        if (!HudOptions.showSubchunk.get())
            return;
        BlockPos pos = f.player.blockPosition();
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        StringBuilder line = new StringBuilder()
                .append("Chunk: ").append(cx).append(' ').append(pos.getY() >> 4).append(' ').append(cz)
                .append(" | Subchunk: ").append(pos.getX() & 15).append(' ').append(pos.getY() & 15).append(' ')
                .append(pos.getZ() & 15);
        Boolean slime = SlimeChunks.isSlimeChunk(f.mc.getSingleplayerServer(), cx, cz);
        if (slime != null)
            line.append(" | Slime Chunk: ").append(slime ? "Yes" : "No");
        f.lines.add(line.toString());
    }

    static void localDifficulty(HudFrame f) {
        if (!HudOptions.showLocalDifficulty.get())
            return;
        DifficultyInstance difficulty = LocalDifficulty.at(f.mc, f.player.blockPosition());
        if (difficulty == null)
            return;
        f.lines.add("Local Diff: " + Fmt.round2(difficulty.getEffectiveDifficulty()) + " | "
                + Fmt.round2(difficulty.getSpecialMultiplier()));
    }

    // "rendered/total", like vanilla F3's E: line. The rendered count is private to
    // LevelRenderer and only published through its debug string, so that is parsed; if
    // the format ever changes the line falls back to the level's total instead of
    // printing garbage.
    static void entities(HudFrame f) {
        if (!HudOptions.showEntities.get())
            return;
        String counts = entityCounts(Compat.get().entityStatistics(f.mc));
        f.lines.add("Entities: " + (counts != null ? counts : String.valueOf(f.level.getEntityCount())));
    }

    /** "rendered/total" out of LevelRenderer's debug string, or null if it is not in there. */
    static String entityCounts(String statistics) {
        if (statistics == null)
            return null;
        Matcher stats = ENTITY_STATS.matcher(statistics);
        return stats.lookingAt() ? stats.group(1) + "/" + stats.group(2) : null;
    }

    // Item total first, then how many entities (stacks on the ground) they are split
    // across. Only items actually in sight count, see DroppedItemScanner; with
    // showAllDroppedItems each figure becomes "seen/all nearby", like vanilla's E: line.
    static void droppedItems(HudFrame f) {
        if (!HudOptions.showDroppedItems.get())
            return;
        boolean all = HudOptions.showAllDroppedItems.get();
        DroppedItemScanner.scan(f.mc, f.player, all, f.partialTick);
        int stacks = DroppedItemScanner.stacks();
        if (!all) {
            f.lines.add("Dropped Items: " + DroppedItemScanner.items() + " (" + stacks
                    + (stacks == 1 ? " stack)" : " stacks)"));
            return;
        }
        int allStacks = DroppedItemScanner.allStacks();
        f.lines.add("Dropped Items: " + DroppedItemScanner.items() + "/" + DroppedItemScanner.allItems()
                + " (" + stacks + "/" + allStacks + (allStacks == 1 ? " stack)" : " stacks)"));
    }

    static void time(HudFrame f) {
        boolean time = HudOptions.showTime.get();
        boolean day = HudOptions.showDay.get();
        if (!time && !day)
            return;
        // The overworld clock, as vanilla's Day # entry reads it on 26.x.
        long totalTicks = f.level.getOverworldClockTime();
        StringBuilder line = new StringBuilder();
        if (time) {
            long ticks = totalTicks % 24000;
            // Tick 0 is 06:00.
            int hour = (int) ((ticks / 1000 + 6) % 24);
            int minute = (int) (ticks % 1000 * 60 / 1000);
            line.append("Time: ").append(Fmt.twoDigits(hour)).append(':').append(Fmt.twoDigits(minute));
        }
        if (day) {
            if (!line.isEmpty())
                line.append(" | ");
            line.append("Day: ").append(totalTicks / 24000);
        }
        f.lines.add(line.toString());
    }

    static void light(HudFrame f) {
        if (!HudOptions.showLight.get())
            return;
        BlockPos pos = f.player.blockPosition();
        int blockLight = f.level.getBrightness(LightLayer.BLOCK, pos);
        int skyLight = f.level.getBrightness(LightLayer.SKY, pos);
        // Red only where hostile mobs can spawn right now, by the same two light tests as
        // Monster#isDarkEnoughToSpawn: block light at or below the dimension's limit (0 in
        // the Overworld), AND the combined light (block, or sky minus the current day/night
        // and storm darkening) within the dimension's spawn light range (0-7 in the
        // Overworld). An open field in daylight has block light 0 but sky 15, and nothing
        // spawns there. A block limit of 15 means light never stops them (the Nether),
        // so there is nothing to warn about there.
        int spawnLimit = f.level.dimensionType().monsterSpawnBlockLightLimit();
        boolean mobsCanSpawn = false;
        if (spawnLimit < 15 && blockLight <= spawnLimit) {
            int combined = f.level.isThundering()
                    ? f.level.getMaxLocalRawBrightness(pos, 10)
                    : f.level.getMaxLocalRawBrightness(pos);
            mobsCanSpawn = combined <= f.level.dimensionType().monsterSpawnLightTest().maxInclusive();
        }
        f.lines.next()
                .add("Light: ")
                .add(String.valueOf(blockLight), mobsCanSpawn ? f.color(HudLines.RED) : HudLines.WHITE)
                .add(" block | " + skyLight + " sky");
    }

    static void biome(HudFrame f) {
        if (!HudOptions.showBiome.get())
            return;
        ResourceKey<Biome> biome = f.level.getBiome(f.player.blockPosition()).unwrapKey().orElse(null);
        f.lines.add("Biome: " + (biome != null ? DisplayNames.biome(biome.identifier()) : "Unknown"));
    }

    static void dimension(HudFrame f) {
        if (HudOptions.showDimension.get())
            f.lines.add("Dimension: " + DisplayNames.dimension(f.level.dimension().identifier()));
    }

    private WorldLines() {
    }
}
