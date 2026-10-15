package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.concurrent.CompletableFuture;

/**
 * Local difficulty, computed the way vanilla F3 does it: from the integrated server's
 * chunk, because the chunk's inhabited time, which drives most of the value, is never
 * sent to the client. A client-side {@code Level#getCurrentDifficultyAt} therefore always
 * sees inhabited time 0 and under-reports. Without an integrated server there is nothing
 * to read, so the line is skipped (vanilla prints "??" there).
 * <p>
 * The server chunk is requested as a future and read with {@code getNow}, again as vanilla
 * does: the render thread must never wait on the server thread.
 */
final class LocalDifficulty {
    private static ServerLevel cachedLevel;
    private static long cachedChunk;
    private static CompletableFuture<LevelChunk> chunk;

    /** Null when unavailable: multiplayer, or the server chunk is not ready yet. */
    static DifficultyInstance at(Minecraft mc, BlockPos pos) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null || mc.level == null)
            return null;
        ServerLevel level = server.getLevel(mc.level.dimension());
        if (level == null)
            return null;

        long chunkKey = ChunkPos.pack(pos);
        if (chunk == null || level != cachedLevel || chunkKey != cachedChunk) {
            cachedLevel = level;
            cachedChunk = chunkKey;
            chunk = level.getChunkSource()
                    .getChunkFuture(pos.getX() >> 4, pos.getZ() >> 4, ChunkStatus.FULL, false)
                    .thenApply(result -> result.orElse(null) instanceof LevelChunk full ? full : null);
        }
        LevelChunk loaded = chunk.getNow(null);
        if (loaded == null)
            return null;
        // The same inputs vanilla's F3 entry uses on 26.x: the overworld clock and the moon
        // brightness at the position.
        return new DifficultyInstance(level.getDifficulty(), level.getOverworldClockTime(), loaded.getInhabitedTime(),
                level.getMoonBrightness(pos));
    }

    private LocalDifficulty() {
    }
}
