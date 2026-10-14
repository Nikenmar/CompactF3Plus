package net.nikenmar.compactf3plus.hud;

import net.nikenmar.compactf3plus.config.HudOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The order the HUD lines are drawn in: the player's saved order ({@link HudOptions#lineOrder})
 * merged with the default one.
 * <p>
 * The saved list only holds lines the player has actually arranged. Any other line, one
 * switched on later or added in a later version, goes right after the line it follows by
 * default, pushing the rest down, until the player moves it.
 */
public final class LineOrder {
    private static final List<String> DEFAULT_IDS = new ArrayList<>();
    private static final Map<String, HudLine> BY_ID = new HashMap<>();

    static {
        for (HudLine line : HudLine.values()) {
            DEFAULT_IDS.add(line.id);
            BY_ID.put(line.id, line);
        }
    }

    // Recomputed only when the saved list changes.
    private static List<String> resolvedFor;
    private static List<HudLine> resolved = List.of(HudLine.values());

    /** Every line, top to bottom, switched on or not. */
    public static List<HudLine> all() {
        List<String> saved = HudOptions.lineOrder.get();
        if (!saved.equals(resolvedFor)) {
            List<HudLine> lines = new ArrayList<>();
            for (String id : OrderLists.merge(saved, DEFAULT_IDS))
                lines.add(BY_ID.get(id));
            resolved = List.copyOf(lines);
            resolvedFor = saved;
        }
        return resolved;
    }

    /** The lines that are switched on, top to bottom: what the Order tab lists. */
    public static List<HudLine> enabled() {
        List<HudLine> lines = new ArrayList<>();
        for (HudLine line : all()) {
            if (line.isEnabled())
                lines.add(line);
        }
        return lines;
    }

    /**
     * Moves a line to {@code target}, a position among the switched-on lines (0 is the top),
     * and saves the result.
     */
    public static void moveTo(HudLine line, int target) {
        List<String> all = new ArrayList<>();
        Set<String> enabled = new HashSet<>();
        for (HudLine candidate : all()) {
            all.add(candidate.id);
            if (candidate.isEnabled())
                enabled.add(candidate.id);
        }
        List<String> saved = OrderLists.moved(all, enabled, new HashSet<>(HudOptions.lineOrder.get()), line.id, target);
        if (saved != null) {
            HudOptions.lineOrder.set(saved);
            HudOptions.save();
        }
    }

    /** Back to the default order. */
    public static void reset() {
        HudOptions.lineOrder.resetToDefault();
        HudOptions.save();
    }

    private LineOrder() {
    }
}
