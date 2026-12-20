//? if !fabric {
package com.cinematicchests.mixin;

import com.cinematicchests.client.HiddenBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if forge {
/*import net.minecraftforge.client.model.data.ModelData;
*///?} else {
import net.neoforged.neoforge.client.model.data.ModelData;
//?}

/**
 * A block a scene draws itself (a placed backpack opening its flap) is left out of its chunk meanwhile. Chunk building runs on
 * its own threads; {@link HiddenBlocks#hidden} is safe there and costs nothing while nothing is hidden. The overload hooked is
 * the loader's (with model data and render type), not vanilla's, so it keeps its name in a Forge jar: not remapped.
 */
@Mixin(BlockRenderDispatcher.class)
public abstract class BlockRenderDispatcherMixin {
    @Inject(method = "renderBatched(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;"
            //? if forge {
            /*+ "Lnet/minecraftforge/client/model/data/ModelData;"
            *///?} else {
            + "Lnet/neoforged/neoforge/client/model/data/ModelData;"
            //?}
            + "Lnet/minecraft/client/renderer/RenderType;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void cinematicchests$hideOpenBag(BlockState state, BlockPos pos, BlockAndTintGetter level, PoseStack pose, VertexConsumer consumer,
            boolean cull, RandomSource random, ModelData data, RenderType type, CallbackInfo ci) {
        if (HiddenBlocks.hidden(pos)) ci.cancel();
    }
}
//?}
