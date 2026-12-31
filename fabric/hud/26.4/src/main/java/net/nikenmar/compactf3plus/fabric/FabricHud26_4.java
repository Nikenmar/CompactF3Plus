package net.nikenmar.compactf3plus.fabric;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.hud.HudRenderer;

final class FabricHud26_4 {
    static void register() {
        HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(CompactF3Plus.MOD_ID, "before_hud"),
                graphics -> CompactF3Plus.onHudPre(Minecraft.getInstance()));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CompactF3Plus.MOD_ID, "hud"),
                graphics -> HudRenderer.render(graphics, graphics.deltaTracker()));
    }
}
