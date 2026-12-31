package net.nikenmar.compactf3plus.neoforge;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.hud.HudRenderer;

final class NeoForgeHud26_4 {
    static void register(IEventBus bus) {
        bus.addListener(RenderHudEvent.Pre.class, event -> CompactF3Plus.onHudPre(Minecraft.getInstance()));
        bus.addListener(RenderHudEvent.Post.class,
                event -> HudRenderer.render(event.getGuiGraphics(), event.getGuiGraphics().deltaTracker()));
    }
}
