//? if !fabric {
package com.cinematicchests.mixin;

import com.cinematicchests.client.WornBackpackClient;
import com.cinematicchests.platform.Platform;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Using a Sophisticated backpack held in hand opens it as a scene, as its key does a worn one. Hooked where the held item is
 * used on its own: in the air, or on a block that did nothing with it (so a chest or a door is still opened with the bag in
 * hand, and a sneaking use still places it).
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void cinematicchests$openHeldBackpack(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (player instanceof LocalPlayer local && Platform.INSTANCE.isModLoaded("sophisticatedbackpacks")
                && WornBackpackClient.useInHand(local, hand)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
//?}
