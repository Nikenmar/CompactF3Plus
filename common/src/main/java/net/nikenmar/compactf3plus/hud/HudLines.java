package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.List;

/**
 * The HUD's lines, as coloured text segments. Lines and segments are pooled and reused
 * across rebuilds, so building the HUD allocates nothing beyond the strings themselves.
 */
public final class HudLines {
    // ARGB with a full alpha byte: 26.x silently skips text whose alpha is 0.
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GREEN = 0xFF55FF55;
    public static final int YELLOW = 0xFFFFFF55;
    public static final int RED = 0xFFFF5555;
    public static final int GREY = 0xFFAAAAAA;

    private final List<Line> lines = new ArrayList<>();
    private int count = 0;
    private int maxWidth = 0;

    void clear() {
        count = 0;
        maxWidth = 0;
    }

    /** Measures every segment once per rebuild; the painter reuses the widths every frame. */
    void measure(Font font) {
        maxWidth = 0;
        for (int i = 0; i < count; i++) {
            Line line = lines.get(i);
            int lineWidth = 0;
            for (int j = 0; j < line.size(); j++) {
                Segment segment = line.get(j);
                segment.width = font.width(segment.text);
                lineWidth += segment.width;
            }
            maxWidth = Math.max(maxWidth, lineWidth);
        }
    }

    /** Width of the widest line, as of the last {@link #measure}. */
    int maxWidth() {
        return maxWidth;
    }

    public Line next() {
        Line line;
        if (count < lines.size()) {
            line = lines.get(count);
            line.clear();
        } else {
            line = new Line();
            lines.add(line);
        }
        count++;
        return line;
    }

    /** Takes back the last {@link #next()} if nothing was written into it. */
    public void dropLastIfEmpty() {
        if (count > 0 && lines.get(count - 1).isEmpty())
            count--;
    }

    /** Shorthand for a single white segment. */
    public void add(String text) {
        next().add(text);
    }

    int size() {
        return count;
    }

    Line get(int index) {
        return lines.get(index);
    }

    public static final class Line {
        private final List<Segment> segments = new ArrayList<>();
        private int count = 0;

        void clear() {
            count = 0;
        }

        public Line add(String text, int color) {
            if (count < segments.size()) {
                segments.get(count).set(text, color);
            } else {
                segments.add(new Segment(text, color));
            }
            count++;
            return this;
        }

        public Line add(String text) {
            return add(text, WHITE);
        }

        public boolean isEmpty() {
            return count == 0;
        }

        int size() {
            return count;
        }

        Segment get(int index) {
            return segments.get(index);
        }
    }

    static final class Segment {
        String text;
        int color;
        // Measured once per rebuild and reused for drawing.
        int width;

        Segment(String text, int color) {
            set(text, color);
        }

        void set(String text, int color) {
            this.text = text;
            this.color = color;
        }
    }
}
