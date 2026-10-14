package net.nikenmar.compactf3plus.fabric.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The frustums the dropped-items count is culled by. NeoForge and Forge expose getFrustum(). */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {

    @Accessor("cullingFrustum")
    Frustum compactf3plus$cullingFrustum();

    @Accessor("capturedFrustum")
    Frustum compactf3plus$capturedFrustum();
}
