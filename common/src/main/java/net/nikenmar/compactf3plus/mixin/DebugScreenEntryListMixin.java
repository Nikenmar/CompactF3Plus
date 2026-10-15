package net.nikenmar.compactf3plus.mixin;

import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.resources.Identifier;
import net.nikenmar.compactf3plus.F3Takeover;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The F3 key and the gizmo. Both are explained in {@link F3Takeover}. */
@Mixin(DebugScreenEntryList.class)
abstract class DebugScreenEntryListMixin {

    // Only the keyboard handler calls this, and only for a plain F3 press.
    @Inject(method = "toggleDebugOverlay()V", at = @At("HEAD"), cancellable = true)
    private void compactf3plus$onF3(CallbackInfo ci) {
        if (F3Takeover.onF3Pressed())
            ci.cancel();
    }

    // Vanilla asks this before drawing the 3D crosshair (and to skip the 2D one).
    @Inject(method = "isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z", at = @At("HEAD"), cancellable = true)
    private void compactf3plus$gizmo(Identifier location, CallbackInfoReturnable<Boolean> cir) {
        if (F3Takeover.wantGizmo() && DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR.equals(location))
            cir.setReturnValue(true);
    }
}
