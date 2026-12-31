package net.nikenmar.compactf3plus.mixin;

import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.nikenmar.compactf3plus.F3Takeover;
import net.nikenmar.compactf3plus.compat.Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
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
    // 26.4 moved the entry into a registry. Exactly one descriptor exists per game.
    @Inject(method = {
            "isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z",
            "isCurrentlyEnabled(Lnet/minecraft/resources/ResourceKey;)Z"
    }, at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void compactf3plus$gizmo(@Coerce Object entry, CallbackInfoReturnable<Boolean> cir) {
        if (F3Takeover.wantGizmo() && Compat.get().isGizmoEntry(entry))
            cir.setReturnValue(true);
    }
}
