package net.nikenmar.compactf3plus.fabric.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.nikenmar.compactf3plus.F3Takeover;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
abstract class DebugScreenOverlayMixin {

    // While replaceF3 is on, the vanilla debug screen never draws, whoever set the flag.
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void compactf3plus$blockVanillaDebugScreen(GuiGraphics guiGraphics, CallbackInfo ci) {
        if (F3Takeover.shouldBlockVanillaDebugScreen())
            ci.cancel();
    }

    // F3+1/2/3. These force the debug flag on without a plain F3 press; vanilla only ever
    // calls them from the keyboard handler, so hooking them is the exact signal.
    @Inject(method = { "toggleProfilerChart", "toggleFpsCharts", "toggleNetworkCharts" }, at = @At("HEAD"))
    private void compactf3plus$onChartToggle(CallbackInfo ci) {
        F3Takeover.onChartKey();
    }
}
