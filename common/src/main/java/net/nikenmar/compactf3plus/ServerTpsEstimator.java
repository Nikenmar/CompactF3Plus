package net.nikenmar.compactf3plus;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;

import java.util.NoSuchElementException;
import java.util.OptionalLong;
import java.util.function.Function;

/**
 * Estimates a remote server's TPS from the time sync it sends anyway.
 * <p>
 * Every 20 of its own ticks a server sends the world's game time: as the vanilla
 * {@link ClientboundSetTimePacket}, or as a loader-specific replacement (a NeoForge server
 * sends NeoForge clients {@code ClientboundCustomSetTimePayload} instead). Platforms that
 * have such a replacement teach the estimator to read it with
 * {@link #setCustomTimeSync}. The game-time gained between two syncs over the wall-clock time
 * between their arrival is the server's tick rate across that stretch. Arrival times
 * carry network jitter, so the estimate spans a window of several syncs, and it stays an
 * estimate: the HUD labels it {@code ~TPS}.
 * <p>
 * The packets are observed by a pass-through Netty handler placed just ahead of the
 * connection's own packet handler. That sees both packet kinds without a mixin and never
 * consumes or alters anything. Arrival is stamped on the Netty thread, the closest the
 * client gets to when the server sent it; the HUD reads on the render thread, hence the
 * synchronization.
 */
public final class ServerTpsEstimator {
    private static final String HANDLER_NAME = "compactf3plus_tps";
    // Name Connection#configurePacketHandler gives its own handler.
    private static final String VANILLA_HANDLER_NAME = "packet_handler";

    // Server ticks between two time syncs (MinecraftServer#tickChildren).
    private static final int TICKS_PER_SYNC = 20;
    // About ten seconds at full speed: long enough to average out jitter, short
    // enough that a lag spike still shows.
    private static final int WINDOW = 10;
    // Fewer syncs than this and one late packet would swing the reading wildly.
    private static final int MIN_SAMPLES = 3;
    // Silence after the last sync longer than this means the server is genuinely
    // behind, not just a packet arriving a little late.
    private static final double STALL_SECONDS = 2.0;

    private static final long[] arrivalNanos = new long[WINDOW];
    private static final long[] gameTimes = new long[WINDOW];
    private static int head;
    private static int count;

    // Reads the game time out of a loader-specific custom payload, or empty if the
    // payload is something else. Set once by the platform; vanilla-only by default.
    private static Function<Object, OptionalLong> customTimeSync = payload -> OptionalLong.empty();

    public static void setCustomTimeSync(Function<Object, OptionalLong> reader) {
        customTimeSync = reader;
    }

    /**
     * Starts listening on a freshly logged-in connection. Integrated-server (memory)
     * connections are skipped: there the real tick time is read from the server itself.
     */
    public static void attach(Connection connection) {
        reset();
        if (connection == null || connection.isMemoryConnection())
            return;
        Channel channel = CompactF3Plus.platform().channel(connection);
        if (channel == null)
            return;
        ChannelPipeline pipeline = channel.pipeline();
        if (pipeline.get(HANDLER_NAME) != null)
            return;
        try {
            pipeline.addBefore(VANILLA_HANDLER_NAME, HANDLER_NAME, new SyncListener());
        } catch (NoSuchElementException | IllegalArgumentException e) {
            // A pipeline laid out differently from vanilla's: no estimate, nothing broken.
        }
    }

    static synchronized void reset() {
        head = 0;
        count = 0;
    }

    /**
     * Ticks per second over the current window, or NaN while there are too few syncs
     * to say anything.
     */
    public static synchronized double estimate() {
        if (count < MIN_SAMPLES)
            return Double.NaN;
        int newest = (head - 1 + WINDOW) % WINDOW;
        int oldest = (head - count + WINDOW) % WINDOW;
        double seconds = (arrivalNanos[newest] - arrivalNanos[oldest]) / 1_000_000_000.0;
        if (seconds <= 0)
            return Double.NaN;
        double tps = (gameTimes[newest] - gameTimes[oldest]) / seconds;

        // The window only moves when a sync arrives, so a server that has stopped
        // would keep showing its last healthy reading. But no sync for S seconds means
        // it has not finished TICKS_PER_SYNC ticks in that time, which caps the rate.
        double sinceLast = (System.nanoTime() - arrivalNanos[newest]) / 1_000_000_000.0;
        if (sinceLast > STALL_SECONDS)
            tps = Math.min(tps, TICKS_PER_SYNC / sinceLast);
        return tps;
    }

    private static synchronized void record(long gameTime, long nanos) {
        if (count > 0) {
            long gained = gameTime - gameTimes[(head - 1 + WINDOW) % WINDOW];
            // A sync covers at most TICKS_PER_SYNC ticks (fewer when frozen, stepped,
            // or when a /time command forces an extra sync). Time going backwards or
            // leaping ahead is a different world, e.g. a proxy moving us to another
            // backend server, so the window starts over from this sample.
            if (gained < 0 || gained > TICKS_PER_SYNC * 2)
                reset();
        }
        arrivalNanos[head] = nanos;
        gameTimes[head] = gameTime;
        head = (head + 1) % WINDOW;
        if (count < WINDOW)
            count++;
    }

    private static final class SyncListener extends ChannelInboundHandlerAdapter {
        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
            if (msg instanceof ClientboundSetTimePacket time) {
                record(time.getGameTime(), System.nanoTime());
            } else if (msg instanceof ClientboundCustomPayloadPacket custom) {
                OptionalLong gameTime = customTimeSync.apply(custom.payload());
                if (gameTime.isPresent())
                    record(gameTime.getAsLong(), System.nanoTime());
            }
            super.channelRead(ctx, msg);
        }
    }

    private ServerTpsEstimator() {
    }
}
