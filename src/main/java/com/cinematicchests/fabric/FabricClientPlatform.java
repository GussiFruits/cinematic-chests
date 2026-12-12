//? if fabric {
/*package com.cinematicchests.fabric;

import com.cinematicchests.platform.ClientPlatform;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/^* Fabric's client side. Sophisticated isn't on Fabric, so its upgrades and filters are left to the defaults (none). ^/
public final class FabricClientPlatform implements ClientPlatform {
    @Override
    public KeyMapping screenKey(String name, InputConstants.Type type, int code, String category) {
        return new ScreenKeyMapping(name, type, code, category);
    }

    @Override
    public boolean modifierHeld(KeyMapping key) {
        // vanilla key bindings have no modifier keys
        return true;
    }

    @Override
    public boolean hasModifier(KeyMapping key) {
        return false;
    }

    @Override
    public InputConstants.Key boundKey(KeyMapping key) {
        return KeyBindingHelper.getBoundKeyOf(key);
    }

    @Override
    public ItemStack pickItem(BlockState state, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        //? if >=1.21.11 {
        /^return state.getCloneItemStack(mc.level, pos, false);
        ^///?} else {
        return state.getBlock().getCloneItemStack(mc.level, pos, state);
        //?}
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
*///?}
