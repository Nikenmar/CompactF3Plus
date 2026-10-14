package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.nikenmar.compactf3plus.F3Takeover;
import net.nikenmar.compactf3plus.config.HudOptions;

/**
 * Builds the compact HUD's lines and draws them. Called after vanilla's HUD, every frame.
 * <p>
 * The lines are rebuilt 20 times a second, the game's own tick rate, and drawn from the
 * last build on the frames in between. Almost everything they show changes once a tick
 * (position, speed, time) or more rarely (FPS once a second), so building and measuring
 * them on each of 200 frames a second produces the same text ten times over.
 */
public final class HudRenderer {
    private static final long REBUILD_INTERVAL_NANOS = 50_000_000L;
    private static final HudFrame FRAME = new HudFrame();
    private static long lastBuildNanos;
    private static boolean built;

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui)
            return;
        if (!F3Takeover.shouldDrawHud(mc))
            return;

        long now = System.nanoTime();
        if (!built || now - lastBuildNanos >= REBUILD_INTERVAL_NANOS) {
            build(mc, deltaTracker);
            lastBuildNanos = now;
            built = true;
        }
        if (FRAME.lines.size() > 0)
            HudPainter.paint(mc, graphics, FRAME.lines);
    }

    private static void build(Minecraft mc, DeltaTracker deltaTracker) {
        HudFrame f = FRAME;
        f.mc = mc;
        f.player = mc.player;
        f.level = mc.level;
        f.useColors = HudOptions.colorIndicators.get();
        f.partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        f.lines.clear();

        // Display order.
        PerformanceLines.fps(f);
        PerformanceLines.lsfg(f);
        PerformanceLines.system(f);
        PerformanceLines.hardware(f);
        WorldLines.coords(f);
        WorldLines.netherCoords(f);
        WorldLines.chunk(f);
        WorldLines.localDifficulty(f);
        WorldLines.entities(f);
        WorldLines.droppedItems(f);
        PlayerLines.session(f);
        PlayerLines.speed(f);
        PlayerLines.facing(f);
        PlayerLines.pitch(f);
        WorldLines.time(f);
        WorldLines.light(f);
        WorldLines.biome(f);
        WorldLines.dimension(f);
        PlayerLines.music(f);
        PlayerLines.durability(f);
        TargetLines.all(f);

        f.lines.measure(mc.font);
        // Nothing keeps the world alive between builds, e.g. after leaving it.
        f.player = null;
        f.level = null;
    }

    private HudRenderer() {
    }
}
