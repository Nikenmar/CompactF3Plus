package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.nikenmar.compactf3plus.config.HudOptions;

/** Draws a frame's lines as a box anchored to the configured screen corner. */
final class HudPainter {
    private static final int LINE_HEIGHT = 10;
    private static final int PADDING = 4;

    static void paint(Minecraft mc, GuiGraphics graphics, HudLines lines) {
        Font font = mc.font;

        int maxWidth = 0;
        for (int i = 0; i < lines.size(); i++) {
            HudLines.Line line = lines.get(i);
            int lineWidth = 0;
            for (int j = 0; j < line.size(); j++) {
                HudLines.Segment segment = line.get(j);
                segment.width = font.width(segment.text);
                lineWidth += segment.width;
            }
            maxWidth = Math.max(maxWidth, lineWidth);
        }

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
