//? if !fabric {
package com.cinematicchests.mixin;

import com.cinematicchests.client.HiddenBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The block {@link EmbeddiumBlockRenderContextMixin} noted as drawn by a scene is left out of Embeddium's chunk. */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap = false)
public abstract class EmbeddiumBlockRendererMixin {
    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true, require = 0)
    private void cinematicchests$hideOpenBag(CallbackInfo ci) {
        if (HiddenBlocks.SKIP_NEXT.get()) {
            HiddenBlocks.SKIP_NEXT.set(false);
            ci.cancel();
        }
    }
}
//?}
