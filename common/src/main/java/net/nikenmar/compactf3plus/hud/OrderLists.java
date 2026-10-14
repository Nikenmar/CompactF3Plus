package net.nikenmar.compactf3plus.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The list arithmetic behind {@link LineOrder}, on plain ids so it can be tested on its own. */
final class OrderLists {

    /**
     * The saved ids that still exist, in their saved order, with every default id missing
     * from them inserted right after the id it follows by default (or first, for the first).
     */
    static List<String> merge(List<String> saved, List<String> defaults) {
        List<String> merged = new ArrayList<>();
        for (String id : saved) {
            if (defaults.contains(id) && !merged.contains(id))
                merged.add(id);
        }
        for (int i = 0; i < defaults.size(); i++) {
            String id = defaults.get(i);
            if (merged.contains(id))
                continue;
            // The default predecessor is always placed by now: from the saved list, or
            // inserted on an earlier pass of this loop.
            int at = i == 0 ? 0 : merged.indexOf(defaults.get(i - 1)) + 1;
            merged.add(at, id);
        }
        return merged;
    }

    /**
     * The list to save after moving {@code id} to {@code target} among the enabled ids, or
     * null if nothing moves. {@code all} is the current full order.
     * <p>
     * Saved: the enabled ids plus the ones arranged before, so a line switched off keeps its
     * place, and a line never arranged stays out and keeps following its default neighbour.
     * Only the enabled ids change places; the others keep their slots.
     */
    static List<String> moved(List<String> all, Set<String> enabled, Set<String> saved, String id, int target) {
        List<String> order = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (String candidate : all) {
            boolean on = enabled.contains(candidate);
            if (!on && !saved.contains(candidate))
                continue;
            if (on)
                slots.add(order.size());
            order.add(candidate);
        }
        int at = slots.indexOf(order.indexOf(id));
        target = Math.max(0, Math.min(slots.size() - 1, target));
        if (at < 0 || target == at)
            return null;
        List<String> visible = new ArrayList<>();
        for (int slot : slots)
            visible.add(order.get(slot));
        visible.add(target, visible.remove(at));
        for (int i = 0; i < slots.size(); i++)
            order.set(slots.get(i), visible.get(i));
        return order;
    }

    private OrderLists() {
    }
}
