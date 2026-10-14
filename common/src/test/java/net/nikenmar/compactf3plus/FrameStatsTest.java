package net.nikenmar.compactf3plus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FrameStatsTest {
    private static final long MS = 1_000_000L;

    private long nanos;

    @BeforeEach
    void reset() {
        nanos = 0;
        FrameStats.reset(nanos);
    }

    // One frame of the given length, with the FPS counter reading fps.
    private void frame(double ms, int fps) {
        nanos += (long) (ms * MS);
        FrameStats.onFrame(nanos, nanos / MS, fps);
    }

    @Test
    void onePercentLowNeedsEnoughFrames() {
        for (int i = 0; i < 99; i++)
            frame(10, 100);
        assertEquals(0, FrameStats.onePercentLow(nanos / MS));
    }

    @Test
    void onePercentLowIsThe99thPercentileFrame() {
        // 600 frames: the slowest 6 are exactly the slowest 1%, so the 99th-percentile
        // frame is still a fast one.
        for (int i = 0; i < 594; i++)
            frame(10, 100);
        for (int i = 0; i < 6; i++)
            frame(50, 100);
        assertEquals(100, FrameStats.onePercentLow(nanos / MS));
    }

    @Test
    void onePercentLowSeesSlowFramesBeyondOnePercent() {
        for (int i = 0; i < 590; i++)
            frame(10, 100);
        for (int i = 0; i < 10; i++)
            frame(50, 100);
        assertEquals(20, FrameStats.onePercentLow(nanos / MS));
    }

    @Test
    void onePercentLowIsRecomputedOnlyEvery250Ms() {
        for (int i = 0; i < 600; i++)
            frame(10, 100);
        long now = nanos / MS;
        assertEquals(100, FrameStats.onePercentLow(now));
        for (int i = 0; i < 600; i++)
            frame(50, 20);
        assertEquals(100, FrameStats.onePercentLow(now + 100));
        assertEquals(20, FrameStats.onePercentLow(now + 250));
    }

    @Test
    void pausesAreNotFrames() {
        for (int i = 0; i < 200; i++)
            frame(10, 100);
        // The game was minimised for five seconds: not a five-second frame.
        frame(5000, 100);
        assertEquals(0.0, FrameStats.stutterPercent(100));
    }

    @Test
    void stutterCountsFramesOverTwiceTheAverage() {
        // Average 100 FPS: 10 ms frames, so a stutter is anything over 20 ms.
        for (int i = 0; i < 95; i++)
            frame(10, 100);
        for (int i = 0; i < 5; i++)
            frame(25, 100);
        assertEquals(5.0, FrameStats.stutterPercent(100));
    }

    @Test
    void stutterIgnoresHitchesShorterThanA60HzFrame() {
        // At 500 FPS twice the average is 4 ms; a 15 ms frame still is not a stutter.
        for (int i = 0; i < 495; i++)
            frame(2, 500);
        for (int i = 0; i < 5; i++)
            frame(15, 500);
        assertEquals(0.0, FrameStats.stutterPercent(500));
    }

    @Test
    void averageFpsIsSampledOncePerSecond() {
        assertEquals(42, FrameStats.avgFps(42));
        // Ten seconds at 100 FPS, then ten at 50.
        for (int i = 0; i < 1000; i++)
            frame(10, 100);
        for (int i = 0; i < 500; i++)
            frame(20, 50);
        assertEquals(20, FrameStats.avgFpsSamples());
        assertEquals(75, FrameStats.avgFps(0));
    }
}
