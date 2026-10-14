package net.nikenmar.compactf3plus.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** What every HUD section needs for one frame. One instance, refilled each frame. */
final class HudFrame {
    Minecraft mc;
    LocalPlayer player;
    ClientLevel level;
    boolean useColors;
    float partialTick;
    // The block under the crosshair, shared by the Crop Growth and Block lines; null if none.
    BlockState target;
    final HudLines lines = new HudLines();

    /** {@code color} when colour indicators are on, plain white otherwise. */
    int color(int color) {
        return useColors ? color : HudLines.WHITE;
    }
}
