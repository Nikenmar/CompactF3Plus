package net.nikenmar.compactf3plus;

import net.minecraft.client.Minecraft;

import java.util.Arrays;

/**
 * Frame-rate statistics behind the FPS, Lag and 1% low readings.
 * <p>
 * Fed from the pre-HUD hook on every frame, whether or not the compact HUD is showing.
 * Sampling only while the HUD was open used to leave the buffers holding frames from
 * whenever it was last open, and turned the gap between two sessions into one huge
 * "frame" that read as a stutter.
 */
public final class FrameStats {
    private static final int AVG_FPS_SECONDS = 60;
    // Average FPS is only trusted once this much history exists (colour thresholds).
    public static final int MIN_AVG_SAMPLES = 10;
    private static final int FRAME_HISTORY = 600;
    // 1% low is recomputed a few times a second: it sorts the frame buffer, and a value
    // changing every frame is unreadable anyway.
    private static final long ONE_PERCENT_LOW_INTERVAL_MS = 250;
    // Below this many frames "the slowest 1%" is one frame or none.
    private static final int ONE_PERCENT_LOW_MIN_FRAMES = 100;
    // A "frame" longer than this is the game not rendering at all (paused, minimised,
    // loading), not a frame, and is left out.
    private static final double MAX_FRAME_MS = 1000;

    private static final int[] fpsHistory = new int[AVG_FPS_SECONDS];
    private static int fpsHistoryIdx = 0;
    private static int fpsHistoryCount = 0;
    private static long fpsHistorySum = 0;
    private static long lastFpsSampleMs = 0;

    private static final double[] frameMs = new double[FRAME_HISTORY];
    private static final double[] frameMsSorted = new double[FRAME_HISTORY];
    private static int frameIdx = 0;
    private static int framesCollected = 0;
    private static long lastFrameNanos = System.nanoTime();

    private static long lastOnePercentLowMs = 0;
    private static int onePercentLowFps = 0;

    /** Once per rendered frame. */
    public static void onFrame(Minecraft mc) {
        onFrame(System.nanoTime(), System.currentTimeMillis(), mc.getFps());
    }

    // The clocks and the FPS reading are passed in so the tests can drive time.
    static void onFrame(long nowNanos, long nowMs, int fps) {
        double deltaMs = (nowNanos - lastFrameNanos) / 1_000_000.0;
        lastFrameNanos = nowNanos;
        if (deltaMs > 0 && deltaMs < MAX_FRAME_MS) {
            frameMs[frameIdx] = deltaMs;
            frameIdx = (frameIdx + 1) % FRAME_HISTORY;
            if (framesCollected < FRAME_HISTORY)
                framesCollected++;
        }

        // Minecraft#getFps() itself only updates once a second.
        if (nowMs - lastFpsSampleMs >= 1000) {
            lastFpsSampleMs = nowMs;
            if (fpsHistoryCount == AVG_FPS_SECONDS)
                fpsHistorySum -= fpsHistory[fpsHistoryIdx];
            else
                fpsHistoryCount++;
            fpsHistory[fpsHistoryIdx] = fps;
            fpsHistorySum += fps;
            fpsHistoryIdx = (fpsHistoryIdx + 1) % AVG_FPS_SECONDS;
        }
    }

    public static int avgFpsSamples() {
        return fpsHistoryCount;
    }

    /** Average over the last minute, or {@code fallback} before the first sample. */
    public static int avgFps(int fallback) {
        return fpsHistoryCount == 0 ? fallback : (int) (fpsHistorySum / fpsHistoryCount);
    }

    /**
     * Share of the last second's worth of frames that took more than twice the average
     * frame time (and at least 16.6 ms, so a high-FPS hitch below one 60 Hz frame does
     * not count), in percent.
     */
    public static double stutterPercent(int avgFps) {
        int framesToCheck = Math.min(framesCollected, Math.max(10, avgFps));
        if (framesToCheck == 0 || avgFps <= 0)
            return 0;
        double threshold = Math.max(1000.0 / avgFps * 2.0, 16.6);
        int stutters = 0;
        int start = frameIdx - framesToCheck;
        if (start < 0)
            start += FRAME_HISTORY;
        for (int i = 0; i < framesToCheck; i++) {
            if (frameMs[(start + i) % FRAME_HISTORY] > threshold)
                stutters++;
        }
        return stutters * 100.0 / framesToCheck;
    }

    /**
     * Frame rate of the slowest 1% of the recent frames, read as the 99th-percentile frame
     * time. 0 while there are too few frames to say.
     */
    public static int onePercentLow() {
        return onePercentLow(System.currentTimeMillis());
    }

    static int onePercentLow(long now) {
        if (now - lastOnePercentLowMs < ONE_PERCENT_LOW_INTERVAL_MS)
            return onePercentLowFps;
        lastOnePercentLowMs = now;

        // Until the ring wraps, the valid frames are exactly 0..framesCollected.
        int n = framesCollected;
        if (n < ONE_PERCENT_LOW_MIN_FRAMES) {
            onePercentLowFps = 0;
            return 0;
        }
        System.arraycopy(frameMs, 0, frameMsSorted, 0, n);
        Arrays.sort(frameMsSorted, 0, n);
        double p99 = frameMsSorted[(int) Math.ceil(n * 0.99) - 1];
        onePercentLowFps = (int) Math.round(1000.0 / p99);
        return onePercentLowFps;
    }

    /** Forgets everything, as if no frame had been seen before {@code nowNanos}. For tests. */
    static void reset(long nowNanos) {
        Arrays.fill(fpsHistory, 0);
        fpsHistoryIdx = 0;
        fpsHistoryCount = 0;
        fpsHistorySum = 0;
        lastFpsSampleMs = Long.MIN_VALUE / 2;
        Arrays.fill(frameMs, 0);
        frameIdx = 0;
        framesCollected = 0;
        lastFrameNanos = nowNanos;
        lastOnePercentLowMs = Long.MIN_VALUE / 2;
        onePercentLowFps = 0;
    }

    private FrameStats() {
    }
}
