package com.cinematicchests.mixin;

import com.cinematicchests.client.StorageNames;
import com.cinematicchests.client.StorageScene;
import dev.dyslexic.cinematic.client.Scene;
import dev.dyslexic.cinematic.client.SceneScreen;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The "move over" label names the station under the cursor: a storage block by the item it gives (see {@link StorageNames}).
 * Mouse buttons other than left and right, which the scene's screen otherwise drops, go to a storage scene first (the sort key
 * may be bound to one).
 */
@Mixin(value = SceneScreen.class, remap = false)
public abstract class SceneScreenMixin {
    @Redirect(method = "drawMoveOver",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getName()Lnet/minecraft/network/chat/MutableComponent;", remap = true))
    private MutableComponent cinematicchests$name(Block block) {
        return StorageNames.of(block, Scene.neighbor);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, remap = true)
    private void cinematicchests$extraButton(double x, double y, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button > 1 && Scene.station instanceof StorageScene<?> scene && scene.extraButton(button)) {
            cir.setReturnValue(true);
        }
    }
}
