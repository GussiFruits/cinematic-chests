//? if fabric {
/*package com.cinematicchests.fabric.mixin;

import com.cinematicchests.fabric.ScreenKeyMapping;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^* Keeps {@link ScreenKeyMapping}s out of vanilla's key-to-binding table for play, and out of the Controls conflict check. ^/
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    //? if >=1.21.11 {
    /^@Inject(method = "registerMapping", at = @At("HEAD"), cancellable = true)
    private void cinematicchests$skipScreenKeys(com.mojang.blaze3d.platform.InputConstants.Key key, CallbackInfo ci) {
        if ((Object) this instanceof ScreenKeyMapping) {
            ci.cancel();
        }
    }
    ^///?} else {
    @Shadow
    @Final
    private static Map<?, KeyMapping> MAP;

    @Redirect(method = {"<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V", "resetMapping"},
            at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object cinematicchests$skipScreenKeys(Map<Object, Object> map, Object key, Object value) {
        if ((Object) map == MAP && value instanceof ScreenKeyMapping) {
            return null;
        }
        return map.put(key, value);
    }
    //?}

    @Inject(method = "same", at = @At("HEAD"), cancellable = true)
    private void cinematicchests$noConflictWithPlay(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        if (((Object) this instanceof ScreenKeyMapping) != (other instanceof ScreenKeyMapping)) {
            cir.setReturnValue(false);
        }
    }
}
*///?}
