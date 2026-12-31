package net.nikenmar.compactf3plus.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.compat.Compat;

/**
 * Fabric entry point. Fabric API covers ticks, key registration, joining a server and the
 * HUD pass; F3, the gizmo, sounds and the network channel go through the shared mixins,
 * the same ones NeoForge applies.
 */
public final class CompactF3PlusFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CompactF3Plus.init(KeyMapping.Category.register(CompactF3Plus.KEY_CATEGORY_ID),
                id -> FabricLoader.getInstance().getModContainer(id)
                        .map(mod -> mod.getMetadata().getName()).orElse(null));
        FabricConfig.load(FabricLoader.getInstance().getConfigDir().resolve(CompactF3Plus.MOD_ID + ".json"));

        KeyMappingHelper.registerKeyMapping(CompactF3Plus.toggleHudKey());
        ClientTickEvents.END_CLIENT_TICK.register(client -> CompactF3Plus.onClientTick());
        if (Compat.get().usesGuiExtractorContext())
            FabricHud26_4.register();
        else
            FabricHud26_3.register();
        ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> CompactF3Plus.onLogin(handler.getConnection()));
    }
}
