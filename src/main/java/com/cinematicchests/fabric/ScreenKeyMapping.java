//? if fabric {
/*package com.cinematicchests.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

/^*
 * A key binding read only in the scenes (which are screens). Vanilla keeps one binding per key for play, so a binding on F or
 * the middle mouse button would take that key from Swap Hands or Pick Block; this kind is kept out of that table
 * ({@link com.cinematicchests.fabric.mixin.KeyMappingMixin}) and doesn't count as a conflict in Controls, as NeoForge's
 * screen-only bindings don't.
 ^/
public final class ScreenKeyMapping extends KeyMapping {
    public ScreenKeyMapping(String name, InputConstants.Type type, int code, String category) {
        super(name, type, code, category);
    }
}
*///?}
