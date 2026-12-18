//? if !fabric {
package com.cinematicchests.mixin;

import com.cinematicchests.platform.Platform;
import dev.dyslexic.cinematic.station.StationEvents;
//? if forge {
/*import net.minecraftforge.event.entity.player.PlayerInteractEvent;
*///?} else {
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A right-click on a placed backpack's rolled-up sleeping bag is Sophisticated's (it unrolls the bag to sleep in), not a
 * request to open the backpack: Cinematic Interactions leaves that click alone, on both sides, and the block's own use runs.
 */
@Mixin(value = StationEvents.class, remap = false)
public abstract class StationEventsMixin {
    @Inject(method = "onRightClickBlock", at = @At("HEAD"), cancellable = true)
    private static void cinematicchests$sleepingBag(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        if (Platform.INSTANCE.isModLoaded("sophisticatedbackpacks")
                && com.cinematicchests.compat.SleepingBags.hitsRolledBag(event.getLevel().getBlockState(event.getPos()), event.getPos(),
                        event.getHitVec().getLocation())) {
            ci.cancel();
        }
    }
}
//?}
