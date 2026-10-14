package net.nikenmar.compactf3plus.forge;

import io.netty.channel.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.F3Takeover;
import net.nikenmar.compactf3plus.Platform;
import net.nikenmar.compactf3plus.hud.HudRenderer;
import net.nikenmar.compactf3plus.hud.MusicTracker;
import net.nikenmar.compactf3plus.screen.CompactF3PlusConfigScreen;

/**
 * Forge entry point. Client-only through {@code clientSideOnly=true} in mods.toml (Forge's
 * {@code @Mod} has no dist parameter): a dedicated server skips the whole jar.
 * <p>
 * Forge 1.21.1 has no per-layer HUD events. Instead its {@link ForgeLayeredDraw} lets mods
 * slot their own layers into the vanilla stack and put conditions on existing ones, which
 * covers every hook this mod needs without a mixin.
 */
@Mod(CompactF3Plus.MOD_ID)
public final class CompactF3PlusForge {
    private static final ResourceLocation PRE_HUD = id("pre_hud");
    private static final ResourceLocation BEFORE_CROSSHAIR = id("before_crosshair");
    private static final ResourceLocation AFTER_CROSSHAIR = id("after_crosshair");
    private static final ResourceLocation COMPACT_HUD = id("compact_hud");

    public CompactF3PlusForge(FMLJavaModLoadingContext context) {
        // Forge patches public accessors for both into Vanilla.
        CompactF3Plus.init(new Platform() {
            @Override
            public Channel channel(Connection connection) {
                return connection.channel();
            }

            @Override
            public Frustum frustum(Minecraft mc) {
                return mc.levelRenderer.getFrustum();
            }
        });
        context.registerConfig(ModConfig.Type.CLIENT, ForgeConfig.build());
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (mc, parent) -> new CompactF3PlusConfigScreen(parent)));

        IEventBus modBus = context.getModEventBus();
        modBus.addListener(EventPriority.NORMAL, false, RegisterKeyMappingsEvent.class,
                event -> event.register(CompactF3Plus.TOGGLE_HUD));
        modBus.addListener(EventPriority.NORMAL, false, AddGuiOverlayLayersEvent.class,
                event -> addLayers(event.getLayeredDraw()));

        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.Post.class,
                event -> CompactF3Plus.onClientTick());
        bus.addListener(EventPriority.NORMAL, false, InputEvent.Key.class,
                event -> CompactF3Plus.onKeyInput(event.getKey(), event.getAction()));
        bus.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingIn.class,
                event -> CompactF3Plus.onLogin(event.getConnection()));
        bus.addListener(EventPriority.NORMAL, false, PlaySoundEvent.class,
                event -> MusicTracker.onSoundPlayed(event.getSound()));
    }

    private static void addLayers(ForgeLayeredDraw root) {
        // First thing in the HUD pass: before the camera overlay, the first vanilla layer.
        root.addBelow(ForgeLayeredDraw.PRE_SLEEP_STACK, PRE_HUD, ForgeLayeredDraw.CAMERA_OVERLAY,
                layer((mc, deltaTracker) -> CompactF3Plus.onHudPre(mc)));

        // Gizmo window around the crosshair. These are separate layers, so the closing one
        // still runs when another mod puts a condition on (hides) the crosshair itself.
        root.addBelow(ForgeLayeredDraw.PRE_SLEEP_STACK, BEFORE_CROSSHAIR, ForgeLayeredDraw.CROSSHAIR,
                layer((mc, deltaTracker) -> F3Takeover.beforeLayer(mc, true)));
        root.addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, AFTER_CROSSHAIR, ForgeLayeredDraw.CROSSHAIR,
                layer((mc, deltaTracker) -> F3Takeover.afterCrosshair(mc)));

        // While replaceF3 is on, the vanilla debug screen never draws, whoever set the flag.
        root.addConditionTo(ForgeLayeredDraw.POST_SLEEP_STACK, ForgeLayeredDraw.DEBUG_OVERLAY,
                () -> !F3Takeover.shouldBlockVanillaDebugScreen());

        // Last layer of the root: drawn on top of everything vanilla drew.
        root.add(COMPACT_HUD, HudRenderer::render);
    }

    private static LayeredDraw.Layer layer(Hook hook) {
        return (guiGraphics, deltaTracker) -> hook.run(Minecraft.getInstance(), deltaTracker);
    }

    private interface Hook {
        void run(Minecraft mc, net.minecraft.client.DeltaTracker deltaTracker);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CompactF3Plus.MOD_ID, path);
    }
}
