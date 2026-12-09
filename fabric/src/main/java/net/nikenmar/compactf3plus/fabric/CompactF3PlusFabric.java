package net.nikenmar.compactf3plus.fabric;

import io.netty.channel.Channel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.network.Connection;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.Platform;
import net.nikenmar.compactf3plus.fabric.mixin.ConnectionAccessor;
import net.nikenmar.compactf3plus.fabric.mixin.LevelRendererAccessor;
import net.nikenmar.compactf3plus.hud.HudRenderer;

/**
 * Fabric entry point. Fabric API covers ticks, key registration, joining a server and the
 * post-HUD draw; the hooks it has no event for (before the HUD, around the crosshair, the
 * vanilla debug screen, sounds, the F3 chart toggles) are mixins.
 */
public final class CompactF3PlusFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // Vanilla keeps both private; accessor mixins reach them.
        CompactF3Plus.init(new Platform() {
            @Override
            public Channel channel(Connection connection) {
                return ((ConnectionAccessor) connection).compactf3plus$channel();
            }

            // Same choice NeoForge's patched getFrustum() makes: the frustum
            // captured for debugging if there is one, else the live culling frustum.
            @Override
            public Frustum frustum(Minecraft mc) {
                LevelRendererAccessor renderer = (LevelRendererAccessor) mc.levelRenderer;
                Frustum captured = renderer.compactf3plus$capturedFrustum();
                return captured != null ? captured : renderer.compactf3plus$cullingFrustum();
            }

            @Override
            public String modName(String modId) {
                return FabricLoader.getInstance().getModContainer(modId)
                        .map(mod -> mod.getMetadata().getName())
                        .orElse(null);
            }
        });
        FabricConfig.load(FabricLoader.getInstance().getConfigDir().resolve(CompactF3Plus.MOD_ID + ".json"));

        KeyBindingHelper.registerKeyBinding(CompactF3Plus.TOGGLE_HUD);
        ClientTickEvents.END_CLIENT_TICK.register(client -> CompactF3Plus.onClientTick());
        HudRenderCallback.EVENT.register(HudRenderer::render);
        ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> CompactF3Plus.onLogin(handler.getConnection()));
    }
}
