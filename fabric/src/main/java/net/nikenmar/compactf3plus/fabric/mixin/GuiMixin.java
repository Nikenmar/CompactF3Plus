package net.nikenmar.compactf3plus.fabric.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.nikenmar.compactf3plus.CompactF3Plus;
import net.nikenmar.compactf3plus.F3Takeover;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The HUD hooks Fabric API has no event for. */
@Mixin(Gui.class)
abstract class GuiMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void compactf3plus$beforeHud(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        CompactF3Plus.onHudPre(Minecraft.getInstance());
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"))
    private void compactf3plus$beforeCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        F3Takeover.beforeLayer(Minecraft.getInstance(), true);
    }

    // Skipped if another mod cancels renderCrosshair; the hotbar hook below and the next
    // frame's pre-HUD hook restore the flag in that case.
    @Inject(method = "renderCrosshair", at = @At("RETURN"))
    private void compactf3plus$afterCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        F3Takeover.afterCrosshair(Minecraft.getInstance());
    }

    // The vanilla layer right after the crosshair.
    @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"))
    private void compactf3plus$beforeHotbar(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        F3Takeover.beforeLayer(Minecraft.getInstance(), false);
    }
}
