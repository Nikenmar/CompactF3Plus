package net.nikenmar.compactf3plus.fabric.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.nikenmar.compactf3plus.hud.MusicTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds the Music line; NeoForge and Forge use their PlaySoundEvent instead. */
@Mixin(SoundManager.class)
abstract class SoundManagerMixin {

    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"))
    private void compactf3plus$onPlay(SoundInstance sound, CallbackInfo ci) {
        MusicTracker.onSoundPlayed(sound);
    }
}
