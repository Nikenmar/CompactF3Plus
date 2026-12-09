package net.nikenmar.compactf3plus.neoforge;

import io.netty.channel.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.network.Connection;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.payload.ClientboundCustomSetTimePayload;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.F3Takeover;
import net.nikenmar.compactf3plus.Platform;
import net.nikenmar.compactf3plus.ServerTpsEstimator;
import net.nikenmar.compactf3plus.hud.HudRenderer;
import net.nikenmar.compactf3plus.hud.MusicTracker;
import net.nikenmar.compactf3plus.screen.CompactF3PlusConfigScreen;

import java.util.OptionalLong;

/**
 * NeoForge entry point. Client-only: without {@code dist = CLIENT} a dedicated server
 * would construct this class and fail on the client classes it references.
 * <p>
 * Everything is wired through NeoForge events; no mixins on this loader.
 */
@Mod(value = CompactF3Plus.MOD_ID, dist = Dist.CLIENT)
public final class CompactF3PlusNeoForge {

    public CompactF3PlusNeoForge(IEventBus modBus, ModContainer container) {
        // NeoForge patches public accessors for both into Vanilla.
        CompactF3Plus.init(new Platform() {
            @Override
            public Channel channel(Connection connection) {
                return connection.channel();
            }

            @Override
            public Frustum frustum(Minecraft mc) {
                return mc.levelRenderer.getFrustum();
            }

            @Override
            public String modName(String modId) {
                return ModList.get().getModContainerById(modId)
                        .map(mod -> mod.getModInfo().getDisplayName())
                        .orElse(null);
            }
        });
        container.registerConfig(ModConfig.Type.CLIENT, NeoForgeConfig.build());
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new CompactF3PlusConfigScreen(parent));
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(CompactF3Plus.TOGGLE_HUD));

        // A NeoForge server sends NeoForge clients its own time-sync payload in place of
        // the vanilla packet; without this the ~TPS estimate would never get a sample.
        ServerTpsEstimator.setCustomTimeSync(payload -> payload instanceof ClientboundCustomSetTimePayload time
                ? OptionalLong.of(time.gameTime())
                : OptionalLong.empty());

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Post.class, event -> CompactF3Plus.onClientTick());
        bus.addListener(RenderGuiEvent.Pre.class, event -> CompactF3Plus.onHudPre(Minecraft.getInstance()));
        bus.addListener(RenderGuiEvent.Post.class,
                event -> HudRenderer.render(event.getGuiGraphics(), event.getPartialTick()));
        bus.addListener(RenderGuiLayerEvent.Pre.class, CompactF3PlusNeoForge::onLayerPre);
        bus.addListener(RenderGuiLayerEvent.Post.class, event -> {
            if (event.getName().equals(VanillaGuiLayers.CROSSHAIR))
                F3Takeover.afterCrosshair(Minecraft.getInstance());
        });
        bus.addListener(InputEvent.Key.class, event -> CompactF3Plus.onKeyInput(event.getKey(), event.getAction()));
        bus.addListener(ClientPlayerNetworkEvent.LoggingIn.class,
                event -> CompactF3Plus.onLogin(event.getConnection()));
        bus.addListener(PlaySoundEvent.class, event -> MusicTracker.onSoundPlayed(event.getSound()));
    }

    private static void onLayerPre(RenderGuiLayerEvent.Pre event) {
        F3Takeover.beforeLayer(Minecraft.getInstance(), event.getName().equals(VanillaGuiLayers.CROSSHAIR));
        if (event.getName().equals(VanillaGuiLayers.DEBUG_OVERLAY) && F3Takeover.shouldBlockVanillaDebugScreen())
            event.setCanceled(true);
    }
}
