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
 * client gets to when the server sent it. The window arithmetic lives in {@link TpsWindow}.
 */
public final class ServerTpsEstimator {
    private static final String HANDLER_NAME = "compactf3plus_tps";
    // Name Connection#configurePacketHandler gives its own handler.
    private static final String VANILLA_HANDLER_NAME = "packet_handler";

    private static final TpsWindow window = new TpsWindow();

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

    private static void reset() {
        window.reset();
    }

    /**
     * Ticks per second over the current window, or NaN while there are too few syncs
     * to say anything.
     */
    public static double estimate() {
        return window.estimate(System.nanoTime());
    }

    private static final class SyncListener extends ChannelInboundHandlerAdapter {
        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
            if (msg instanceof ClientboundSetTimePacket time) {
                window.record(time.getGameTime(), System.nanoTime());
            } else if (msg instanceof ClientboundCustomPayloadPacket custom) {
                OptionalLong gameTime = customTimeSync.apply(custom.payload());
                if (gameTime.isPresent())
                    window.record(gameTime.getAsLong(), System.nanoTime());
            }
            super.channelRead(ctx, msg);
        }
    }

    private ServerTpsEstimator() {
    }
}
