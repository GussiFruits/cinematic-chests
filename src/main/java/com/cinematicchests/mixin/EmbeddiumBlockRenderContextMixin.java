//? if !fabric {
package com.cinematicchests.mixin;

import com.cinematicchests.client.HiddenBlocks;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if forge {
/*import net.minecraftforge.client.model.data.ModelData;
*///?} else {
import net.neoforged.neoforge.client.model.data.ModelData;
//?}

/**
 * Embeddium (Sodium on Forge) builds its chunks itself: it is told each block here, then asked to draw it
 * ({@link EmbeddiumBlockRendererMixin}). A block a scene draws itself is noted for that. Applied only when Embeddium is installed.
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderContext", remap = false)
public abstract class EmbeddiumBlockRenderContextMixin {
    @Inject(method = "update", at = @At("HEAD"), require = 0)
    private void cinematicchests$noteHidden(BlockPos pos, BlockPos origin, BlockState state, BakedModel model, long seed,
            ModelData data, RenderType type, CallbackInfo ci) {
        HiddenBlocks.SKIP_NEXT.set(HiddenBlocks.hidden(pos));
    }
}
//?}
