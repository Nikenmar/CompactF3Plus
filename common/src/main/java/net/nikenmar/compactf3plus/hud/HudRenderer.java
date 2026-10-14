package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.nikenmar.compactf3plus.F3Takeover;
import net.nikenmar.compactf3plus.config.HudOptions;

/** Builds the compact HUD's lines for the frame and draws them. Called after vanilla's HUD. */
public final class HudRenderer {
    private static final HudFrame FRAME = new HudFrame();

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui)
            return;
        if (!F3Takeover.shouldDrawHud(mc))
            return;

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

        if (f.lines.size() > 0)
            HudPainter.paint(mc, graphics, f.lines);
    }

    private HudRenderer() {
    }
}
