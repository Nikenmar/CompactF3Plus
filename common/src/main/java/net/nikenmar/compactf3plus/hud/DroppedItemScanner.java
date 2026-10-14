package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.nikenmar.compactf3plus.CompactF3Plus;

/**
 * Counts only the dropped items the player could see with their own eyes: inside the
 * view frustum, within entity render distance, and with a clear line from the camera.
 * Items the client knows about but that are off screen or behind blocks are left out on
 * purpose, so the line can never act as an item ESP.
 */
final class DroppedItemScanner {
    // Each candidate costs a raycast, so the count is refreshed a few times a second.
    private static final long SCAN_INTERVAL_MS = 250;
    private static long lastScan = 0;
    private static int stacks = 0;
    private static int items = 0;

    static int stacks() {
        return stacks;
    }

    static int items() {
        return items;
    }

    static void scan(Minecraft mc, LocalPlayer player) {
        long now = System.currentTimeMillis();
        if (now - lastScan < SCAN_INTERVAL_MS)
            return;
        lastScan = now;
        stacks = 0;
        items = 0;

        ClientLevel level = mc.level;
        Frustum frustum = CompactF3Plus.platform().frustum(mc);
        if (level == null || frustum == null)
            return;

        // The camera, not the player's eyes, so third-person view counts what is on screen.
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || item.isRemoved())
                continue;
            // Vanilla's own render check (distance + inflated frustum), then a strict
            // frustum test so items just past the screen edge stay out.
            if (!dispatcher.shouldRender(item, frustum, eye.x, eye.y, eye.z)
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
    }

    private DroppedItemScanner() {
    }
}
