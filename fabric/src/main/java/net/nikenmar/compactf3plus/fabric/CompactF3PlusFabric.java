package net.nikenmar.compactf3plus.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.hud.HudRenderer;

/**
 * Fabric entry point. Fabric API covers ticks, key registration, joining a server and the
 * HUD pass; F3, the gizmo, sounds and the network channel go through the shared mixins,
 * the same ones NeoForge applies.
 */
public final class CompactF3PlusFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CompactF3Plus.init(KeyMapping.Category.register(CompactF3Plus.KEY_CATEGORY_ID));
        FabricConfig.load(FabricLoader.getInstance().getConfigDir().resolve(CompactF3Plus.MOD_ID + ".json"));

        KeyMappingHelper.registerKeyMapping(CompactF3Plus.toggleHudKey());
        ClientTickEvents.END_CLIENT_TICK.register(client -> CompactF3Plus.onClientTick());
        // First and last HUD element: before vanilla's layers and on top of them.
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(CompactF3Plus.MOD_ID, "before_hud"),
                (graphics, deltaTracker) -> CompactF3Plus.onHudPre(Minecraft.getInstance()));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CompactF3Plus.MOD_ID, "hud"),
                HudRenderer::render);
        ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> CompactF3Plus.onLogin(handler.getConnection()));
    }
}
