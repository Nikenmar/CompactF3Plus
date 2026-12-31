package net.nikenmar.compactf3plus.neoforge;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.hud.HudRenderer;

final class NeoForgeHud26_3 {
    static void register(IEventBus bus) {
        bus.addListener(RenderGuiEvent.Pre.class, event -> CompactF3Plus.onHudPre(Minecraft.getInstance()));
        bus.addListener(RenderGuiEvent.Post.class,
                event -> HudRenderer.render(event.getGuiGraphics(), event.getPartialTick()));
    }
}
