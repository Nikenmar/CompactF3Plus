package net.nikenmar.compactf3plus.neoforge;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.config.HudOptions;
import net.nikenmar.compactf3plus.config.JsonConfigFile;
import net.nikenmar.compactf3plus.hud.HudRenderer;
import net.nikenmar.compactf3plus.screen.CompactF3PlusConfigScreen;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * NeoForge entry point. Client-only: without {@code dist = CLIENT} a dedicated server
 * would construct this class and fail on the client classes it references.
 * <p>
 * Events cover registration, ticks, the HUD pass and joining a server; F3, the gizmo,
 * sounds and the network channel go through the shared mixins (declared in
 * neoforge.mods.toml), the same ones Fabric applies.
 */
@Mod(value = CompactF3Plus.MOD_ID, dist = Dist.CLIENT)
public final class CompactF3PlusNeoForge {

    public CompactF3PlusNeoForge(IEventBus modBus, ModContainer container) {
        // Registered through the event below, as NeoForge asks, not through the vanilla
        // registry it deprecates.
        KeyMapping.Category category = new KeyMapping.Category(CompactF3Plus.KEY_CATEGORY_ID);
        CompactF3Plus.init(category);
        // Up to 1.1.6 the 26.x builds kept their settings in compactf3plus.json on NeoForge
        // too. On the first start without the TOML they are carried over, once.
        Path configDir = FMLPaths.CONFIGDIR.get();
        Path oldJson = configDir.resolve(CompactF3Plus.MOD_ID + ".json");
        boolean carryOver = !Files.exists(configDir.resolve(CompactF3Plus.MOD_ID + "-client.toml"))
                && Files.exists(oldJson);
        var spec = NeoForgeConfig.build();
        container.registerConfig(ModConfig.Type.CLIENT, spec);
        if (carryOver) {
            modBus.addListener(ModConfigEvent.Loading.class, event -> {
                if (event.getConfig().getSpec() == spec && JsonConfigFile.read(oldJson)) {
                    HudOptions.save();
                    LoggerFactory.getLogger(CompactF3Plus.MOD_ID).info("Carried the settings in {} over", oldJson);
                }
            });
        }
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new CompactF3PlusConfigScreen(parent));
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(category);
            event.register(CompactF3Plus.toggleHudKey());
        });

        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Post.class, event -> CompactF3Plus.onClientTick());
        bus.addListener(RenderGuiEvent.Pre.class, event -> CompactF3Plus.onHudPre(Minecraft.getInstance()));
        bus.addListener(RenderGuiEvent.Post.class,
                event -> HudRenderer.render(event.getGuiGraphics(), event.getPartialTick()));
        bus.addListener(ClientPlayerNetworkEvent.LoggingIn.class,
                event -> CompactF3Plus.onLogin(event.getConnection()));
    }
}
