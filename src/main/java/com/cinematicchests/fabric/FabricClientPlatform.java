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

    @Override
    public void clickTank(int containerId, BlockPos pos, int side) {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.cinematicchests.TankClickPayload(containerId, pos, side));
    }

    @Override
    public java.util.List<com.cinematicchests.client.Tanks.Tank> tanks(net.minecraft.world.level.Level level, BlockPos pos,
                                                                        @javax.annotation.Nullable net.minecraft.core.Direction side) {
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> storage =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(level, pos, side);
        if (storage == null) return java.util.List.of();
        java.util.List<com.cinematicchests.client.Tanks.Tank> out = new java.util.ArrayList<>();
        // amounts in droplets, 81 to the millibucket
        for (net.fabricmc.fabric.api.transfer.v1.storage.StorageView<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> view : storage) {
            long capacity = view.getCapacity() / 81;
            if (capacity <= 0) continue;
            net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant fluid = view.getResource();
            boolean empty = view.isResourceBlank() || view.getAmount() <= 0;
            int tint = empty ? -1 : net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering.getColor(fluid);
            out.add(new com.cinematicchests.client.Tanks.Tank(empty ? net.minecraft.world.level.material.Fluids.EMPTY : fluid.getFluid(),
                    empty ? 0 : view.getAmount() / 81, capacity, tint,
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes.getName(fluid)));
        }
        return out;
    }
}
*///?}
