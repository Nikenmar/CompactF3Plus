package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.nikenmar.compactf3plus.F3Takeover;
import net.nikenmar.compactf3plus.compat.Compat;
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

    public static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || Compat.get().isHudHidden(mc))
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

        TargetLines.prepare(f);
        // In the player's order (the Order tab). Each line checks its own toggles.
        for (HudLine line : LineOrder.all())
            line.builder.accept(f);

        f.lines.measure(mc.font);
        // Nothing keeps the world alive between builds, e.g. after leaving it.
        f.player = null;
        f.level = null;
        f.target = null;
    }

    private HudRenderer() {
    }
}
