package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.nikenmar.compactf3plus.config.HudOptions;

/**
 * Draws the built lines as a box anchored to the configured screen corner. Runs every
 * frame, so it only positions and draws: the widths were measured when the lines were built.
 * <p>
 * Everything goes out in one batch. Outside drawManaged, every fill and drawString in
 * 1.21.1 ends the batch on its own, one draw call per text segment, and those calls were
 * most of the HUD's cost. Vanilla's F3 screen batches its lines the same way.
 */
final class HudPainter {
    private static final int LINE_HEIGHT = 10;
    private static final int PADDING = 4;

    @SuppressWarnings("deprecation") // drawManaged is deprecated in 1.21.1, yet vanilla F3 uses it
    static void paint(Minecraft mc, GuiGraphics graphics, HudLines lines) {
        graphics.drawManaged(() -> draw(mc, graphics, lines));
    }

    private static void draw(Minecraft mc, GuiGraphics graphics, HudLines lines) {
        Font font = mc.font;
        int maxWidth = lines.maxWidth();

        // Offsets are the gap between the box edge and the anchored corner, so the panel
        // grows away from that corner and never drifts off screen.
        int boxWidth = maxWidth + PADDING * 2;
        int boxHeight = lines.size() * LINE_HEIGHT + PADDING * 2;
        int anchor = HudOptions.hudAnchor.get();
        boolean anchorRight = anchor == 1 || anchor == 3;
        boolean anchorBottom = anchor == 2 || anchor == 3;
        int boxX = anchorRight
                ? mc.getWindow().getGuiScaledWidth() - boxWidth - HudOptions.hudOffsetX.get()
                : HudOptions.hudOffsetX.get();
        int boxY = anchorBottom
                ? mc.getWindow().getGuiScaledHeight() - boxHeight - HudOptions.hudOffsetY.get()
                : HudOptions.hudOffsetY.get();

        int alpha = (int) (HudOptions.backgroundOpacity.get() / 100.0f * 255.0f);
        if (alpha > 0)
            graphics.fill(boxX, boxY, boxX + boxWidth, boxY + boxHeight, alpha << 24);

        boolean shadow = HudOptions.textShadow.get();
        int y = boxY + PADDING;
        for (int i = 0; i < lines.size(); i++) {
            HudLines.Line line = lines.get(i);
            int x = boxX + PADDING;
            for (int j = 0; j < line.size(); j++) {
                HudLines.Segment segment = line.get(j);
                graphics.drawString(font, segment.text, x, y, segment.color, shadow);
                x += segment.width;
            }
            y += LINE_HEIGHT;
        }
    }

    private HudPainter() {
    }
}
