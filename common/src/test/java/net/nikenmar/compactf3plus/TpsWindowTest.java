package net.nikenmar.compactf3plus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TpsWindowTest {
    private static final long SECOND = 1_000_000_000L;

    private TpsWindow window;

    @BeforeEach
    void reset() {
        window = new TpsWindow();
    }

    // A time sync every interval, the game time advancing ticksPerSync each time.
    private long syncs(int count, long startNanos, long intervalNanos, long startTick, int ticksPerSync) {
        long now = startNanos;
        for (int i = 0; i < count; i++) {
            window.record(startTick + (long) i * ticksPerSync, now);
            now += intervalNanos;
        }
        return now - intervalNanos;
    }

    @Test
    void tooFewSyncsSayNothing() {
        long last = syncs(2, 0, SECOND, 0, 20);
        assertTrue(Double.isNaN(window.estimate(last)));
    }

    @Test
    void healthyServer() {
        long last = syncs(10, 0, SECOND, 1000, 20);
        assertEquals(20.0, window.estimate(last), 1e-9);
    }

    @Test
    void laggingServer() {
        // 20 ticks every two seconds: 10 TPS.
        long last = syncs(10, 0, 2 * SECOND, 0, 20);
        assertEquals(10.0, window.estimate(last), 1e-9);
    }

    @Test
    void stoppedServerDropsInsteadOfFreezing() {
        long last = syncs(10, 0, SECOND, 0, 20);
        // No sync for five seconds: at most 20 ticks in that time.
        assertEquals(4.0, window.estimate(last + 5 * SECOND), 1e-9);
        // A late packet within the stall allowance changes nothing.
        assertEquals(20.0, window.estimate(last + SECOND), 1e-9);
    }

    @Test
    void anotherWorldStartsTheWindowOver() {
        long last = syncs(10, 0, SECOND, 0, 20);
        // A proxy moved us to a backend whose game time is far ahead.
        window.record(500_000, last + SECOND);
        assertTrue(Double.isNaN(window.estimate(last + SECOND)));
        syncs(3, last + 2 * SECOND, SECOND, 500_020, 20);
        assertEquals(20.0, window.estimate(last + 4 * SECOND), 1e-9);
    }

    @Test
    void timeGoingBackwardsStartsTheWindowOver() {
        long last = syncs(10, 0, SECOND, 10_000, 20);
        window.record(100, last + SECOND);
        assertTrue(Double.isNaN(window.estimate(last + SECOND)));
    }

    @Test
    void theWindowForgetsOldLag() {
        // Ten slow syncs, then ten healthy ones: only the healthy ones are in the window.
        long last = syncs(10, 0, 2 * SECOND, 0, 20);
        last = syncs(10, last + SECOND, SECOND, 200, 20);
        assertEquals(20.0, window.estimate(last), 1e-9);
    }
}
