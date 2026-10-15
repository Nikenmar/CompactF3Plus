package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.nikenmar.compactf3plus.compat.Compat;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Counts only the dropped items the player could see with their own eyes: inside the
 * view frustum, within entity render distance, and with a clear line from the camera.
 * Items the client knows about but that are off screen or behind blocks are left out on
 * purpose, so the line can never act as an item ESP.
 * <p>
 * Optionally also a total of every dropped item nearby, seen or not. It is a bare number,
 * no position or direction, the same kind of figure vanilla F3 shows for all entities.
 * In multiplayer it is what the server has sent the client, which is limited by the
 * server's entity tracking range, not by render distance. In singleplayer it is read
 * from the integrated server, over the chunks within its view distance.
 */
final class DroppedItemScanner {
    // Each candidate costs a raycast, so the count is refreshed a few times a second.
    private static final long SCAN_INTERVAL_MS = 250;
    // The server-side total walks every item in the level, so it is refreshed less often.
    private static final long SERVER_SCAN_INTERVAL_MS = 1000;

    private static long lastScan = 0;
    private static int stacks = 0;
    private static int items = 0;
    private static int allStacks = 0;
    private static int allItems = 0;

    private static long lastServerScan = 0;
    private static final AtomicBoolean serverScanPending = new AtomicBoolean();
    // Written on the server thread, read on the render thread. One immutable record keeps
    // the figures consistent; it also names the world it was counted in, so a count from
    // the previous world or dimension is never shown.
    private record ServerTotal(IntegratedServer server, ResourceKey<Level> dimension, int stacks, int items) {
    }

    private static volatile ServerTotal serverTotal = null;

    static int stacks() {
        return stacks;
    }

    static int items() {
        return items;
    }

    static int allStacks() {
        return allStacks;
    }

    static int allItems() {
        return allItems;
    }

    static void scan(Minecraft mc, LocalPlayer player, boolean withTotal, float partialTick) {
        long now = System.currentTimeMillis();
        if (now - lastScan < SCAN_INTERVAL_MS)
            return;
        lastScan = now;
        stacks = 0;
        items = 0;
        int clientStacks = 0;
        int clientItems = 0;

        ClientLevel level = mc.level;
        // The camera, not the player's eyes, so third-person view counts what is on screen.
        // Its culling frustum is the one the level was last rendered with (or the one
        // frozen for debugging, as vanilla culls with that one too).
        Camera camera = Compat.get().mainCamera(mc);
        Frustum frustum = camera.getCullFrustum();
        if (level == null || frustum == null)
            return;
        Vec3 eye = camera.position();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || item.isRemoved())
                continue;
            clientStacks++;
            clientItems += item.getItem().getCount();
            // Vanilla's own render check (distance + inflated frustum), then a strict
            // frustum test so items just past the screen edge stay out.
            if (!Compat.get().shouldRender(mc, item, frustum, eye.x, eye.y, eye.z, partialTick)
                    || !frustum.isVisible(item.getBoundingBox()))
                continue;
            // VISUAL shapes let the ray through glass and other see-through blocks; fluids
            // are ignored because an item under water is still visible.
            HitResult hit = level.clip(new ClipContext(eye, item.getBoundingBox().getCenter(),
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS)
                continue;
            stacks++;
            items += item.getItem().getCount();
        }

        if (!withTotal)
            return;
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            serverTotal = null;
            allStacks = clientStacks;
            allItems = clientItems;
            return;
        }
        requestServerTotal(server, mc, player, now);
        ServerTotal total = serverTotal;
        boolean current = total != null && total.server() == server && total.dimension() == level.dimension();
        // Until the server answers, the client's own count is the best there is.
        allStacks = current ? total.stacks() : clientStacks;
        allItems = current ? total.items() : clientItems;
    }

    // Asks the server thread for a count and returns at once: the render thread never waits
    // on the server, and server entities are only ever touched on their own thread.
    private static void requestServerTotal(IntegratedServer server, Minecraft mc, LocalPlayer player,
            long now) {
        if (now - lastServerScan < SERVER_SCAN_INTERVAL_MS || !serverScanPending.compareAndSet(false, true))
            return;
        lastServerScan = now;
        ResourceKey<Level> dimension = mc.level.dimension();
        ChunkPos center = player.chunkPosition();
        server.execute(() -> {
            try {
                ServerLevel level = server.getLevel(dimension);
                if (level == null)
                    return;
                int radius = server.getPlayerList().getViewDistance();
                int countedStacks = 0;
                int countedItems = 0;
                for (ItemEntity item : level.getEntities(Compat.get().itemEntityType(), item -> !item.isRemoved())) {
                    ChunkPos pos = item.chunkPosition();
                    if (Math.abs(pos.x() - center.x()) > radius || Math.abs(pos.z() - center.z()) > radius)
                        continue;
                    countedStacks++;
                    countedItems += item.getItem().getCount();
                }
                serverTotal = new ServerTotal(server, dimension, countedStacks, countedItems);
            } finally {
                serverScanPending.set(false);
            }
        });
    }

    private DroppedItemScanner() {
    }
}
