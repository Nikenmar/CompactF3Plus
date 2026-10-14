package net.nikenmar.compactf3plus;

/**
 * The arithmetic behind {@link ServerTpsEstimator}: a window of the last few time syncs,
 * each a game time and the moment it arrived. The game time gained across the window over
 * the wall-clock time it took is the server's tick rate.
 * <p>
 * Syncs are recorded on the Netty thread and read on the render thread, hence the
 * synchronization. Kept apart from the Netty side so it can be tested without a connection.
 */
final class TpsWindow {
    // Server ticks between two time syncs (MinecraftServer#tickChildren).
    private static final int TICKS_PER_SYNC = 20;
    // About ten seconds at full speed: long enough to average out jitter, short
    // enough that a lag spike still shows.
    private static final int SIZE = 10;
    // Fewer syncs than this and one late packet would swing the reading wildly.
    private static final int MIN_SAMPLES = 3;
    // Silence after the last sync longer than this means the server is genuinely
    // behind, not just a packet arriving a little late.
    private static final double STALL_SECONDS = 2.0;

    private final long[] arrivalNanos = new long[SIZE];
    private final long[] gameTimes = new long[SIZE];
    private int head;
    private int count;

    synchronized void reset() {
        head = 0;
        count = 0;
    }

    /**
     * Ticks per second over the current window as of {@code nowNanos}, or NaN while there
     * are too few syncs to say anything.
     */
    synchronized double estimate(long nowNanos) {
        if (count < MIN_SAMPLES)
            return Double.NaN;
        int newest = (head - 1 + SIZE) % SIZE;
        int oldest = (head - count + SIZE) % SIZE;
        double seconds = (arrivalNanos[newest] - arrivalNanos[oldest]) / 1_000_000_000.0;
        if (seconds <= 0)
            return Double.NaN;
        double tps = (gameTimes[newest] - gameTimes[oldest]) / seconds;

        // The window only moves when a sync arrives, so a server that has stopped
        // would keep showing its last healthy reading. But no sync for S seconds means
        // it has not finished TICKS_PER_SYNC ticks in that time, which caps the rate.
        double sinceLast = (nowNanos - arrivalNanos[newest]) / 1_000_000_000.0;
        if (sinceLast > STALL_SECONDS)
            tps = Math.min(tps, TICKS_PER_SYNC / sinceLast);
        return tps;
    }

    synchronized void record(long gameTime, long nanos) {
        if (count > 0) {
            long gained = gameTime - gameTimes[(head - 1 + SIZE) % SIZE];
            // A sync covers at most TICKS_PER_SYNC ticks (fewer when frozen, stepped,
            // or when a /time command forces an extra sync). Time going backwards or
            // leaping ahead is a different world, e.g. a proxy moving us to another
            // backend server, so the window starts over from this sample.
            if (gained < 0 || gained > TICKS_PER_SYNC * 2)
                reset();
        }
        arrivalNanos[head] = nanos;
        gameTimes[head] = gameTime;
        head = (head + 1) % SIZE;
        if (count < SIZE)
            count++;
    }
}
