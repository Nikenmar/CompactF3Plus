package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/**
 * Slime-chunk test with vanilla's own seeding ({@code WorldgenRandom#seedSlimeChunk}, the
 * call the slime spawn rules use), cached for the chunk the player stands in.
 * Needs the world seed, so only works on an integrated server.
 */
final class SlimeChunks {
    private static final long SLIME_SALT = 987234911L;

    private static long cachedSeed;
    private static int cachedX = Integer.MIN_VALUE;
    private static int cachedZ = Integer.MIN_VALUE;
    private static boolean cachedResult;

    /** Null without an integrated server (the seed is not known client-side). */
    static Boolean isSlimeChunk(IntegratedServer server, int chunkX, int chunkZ) {
        if (server == null)
            return null;
        long seed = server.getWorldData().worldGenOptions().seed();
        if (seed != cachedSeed || chunkX != cachedX || chunkZ != cachedZ) {
            cachedSeed = seed;
            cachedX = chunkX;
            cachedZ = chunkZ;
            cachedResult = WorldgenRandom.seedSlimeChunk(chunkX, chunkZ, seed, SLIME_SALT).nextInt(10) == 0;
        }
        return cachedResult;
    }

    private SlimeChunks() {
    }
}
