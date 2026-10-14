package net.nikenmar.compactf3plus.hud;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OrderListsTest {
    private static final List<String> DEFAULTS = List.of("a", "b", "c", "d", "e");

    @Test
    void nothingSavedIsTheDefaultOrder() {
        assertEquals(DEFAULTS, OrderLists.merge(List.of(), DEFAULTS));
    }

    @Test
    void unsavedLinesFollowTheirDefaultPredecessor() {
        // b comes after a by default, d after c.
        assertEquals(List.of("e", "a", "b", "c", "d"), OrderLists.merge(List.of("e", "a", "c"), DEFAULTS));
        // a is first by default: it goes on top.
        assertEquals(List.of("a", "c", "d", "e", "b"), OrderLists.merge(List.of("c", "b"), DEFAULTS));
    }

    @Test
    void unknownAndRepeatedIdsAreDropped() {
        // c, d and e follow b, their default predecessor chain, wherever b went.
        assertEquals(List.of("b", "c", "d", "e", "a"), OrderLists.merge(List.of("gone", "b", "b", "a"), DEFAULTS));
    }

    @Test
    void firstMoveSavesOnlyTheLinesOnScreen() {
        // a, c and e are on; e goes to the top.
        List<String> saved = OrderLists.moved(DEFAULTS, Set.of("a", "c", "e"), Set.of(), "e", 0);
        assertEquals(List.of("e", "a", "c"), saved);
        // b, switched on later, shows up where it sits by default: right after a.
        assertEquals(List.of("e", "a", "b", "c", "d"), OrderLists.merge(saved, DEFAULTS));
    }

    @Test
    void aSwitchedOffLineKeepsItsArrangedPlace() {
        List<String> all = List.of("e", "a", "b", "c", "d");
        Set<String> saved = new HashSet<>(List.of("e", "a", "b", "c"));
        // b is off now; c goes to the top. b stays between e and a, the slots around it move.
        assertEquals(List.of("c", "e", "b", "a"), OrderLists.moved(all, Set.of("e", "a", "c"), saved, "c", 0));
    }

    @Test
    void moveOneDownAndClamp() {
        Set<String> on = Set.copyOf(DEFAULTS);
        assertEquals(List.of("b", "a", "c", "d", "e"), OrderLists.moved(DEFAULTS, on, Set.of(), "a", 1));
        assertEquals(List.of("b", "c", "d", "e", "a"), OrderLists.moved(DEFAULTS, on, Set.of(), "a", 99));
        assertNull(OrderLists.moved(DEFAULTS, on, Set.of(), "a", -5));
        assertNull(OrderLists.moved(DEFAULTS, on, Set.of(), "e", 4));
    }

    @Test
    void aLineThatIsOffDoesNotMove() {
        assertNull(OrderLists.moved(DEFAULTS, Set.of("a", "b"), Set.of(), "d", 0));
    }
}
