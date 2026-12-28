//? if neoforge {
package com.cinematicchests.neoforge;

import com.cinematicchests.SetFilterSlotPayload;
import com.cinematicchests.client.GuardedRack;
import com.cinematicchests.client.UpgradeRack;
import com.cinematicchests.client.compat.SophisticatedRack;
import com.cinematicchests.compat.SophisticatedFilters;
import com.cinematicchests.platform.ClientPlatform;
import com.mojang.blaze3d.platform.InputConstants;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * NeoForge's client side: screen-only key bindings with modifiers, and Sophisticated's upgrades and filters. Sophisticated is
 * called by name: a version that changed what is called switches the support off for the session ({@link GuardedRack}).
 */
public final class NeoForgeClientPlatform implements ClientPlatform {
    private static final String SOPHISTICATED = "sophisticatedcore";

    @Override
    public KeyMapping screenKey(String name, InputConstants.Type type, int code, String category) {
        return new KeyMapping(name, KeyConflictContext.GUI, type, code, category);
    }

    @Override
    public boolean modifierHeld(KeyMapping key) {
        KeyModifier modifier = key.getKeyModifier();
        return modifier == KeyModifier.NONE || modifier.isActive(KeyConflictContext.GUI);
    }

    @Override
    public boolean hasModifier(KeyMapping key) {
        return key.getKeyModifier() != KeyModifier.NONE;
    }

    @Override
    public InputConstants.Key boundKey(KeyMapping key) {
        return key.getKey();
    }

    @Override
    public ItemStack pickItem(BlockState state, BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        return state.getCloneItemStack(new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false), mc.level, pos, mc.player);
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private static boolean sophisticated() {
        return ModList.get().isLoaded(SOPHISTICATED) && !GuardedRack.broken();
    }

    @Nullable
    @Override
    public UpgradeRack upgradeRack(AbstractContainerMenu menu) {
        if (sophisticated()) {
            try {
                UpgradeRack rack = SophisticatedRack.of(menu);
                return rack == null ? null : GuardedRack.wrap(rack);
            } catch (LinkageError e) {
                GuardedRack.fail(e);
            }
        }
        return null;
    }

    @Override
    public boolean isFilterSlot(AbstractContainerMenu menu, int index) {
        if (!sophisticated()) {
            return false;
        }
        try {
            return SophisticatedFilters.isFilterSlot(menu, index);
        } catch (LinkageError e) {
            GuardedRack.fail(e);
            return false;
        }
    }

    @Override
    public java.util.List<com.cinematicchests.client.Tanks.Tank> tanks(net.minecraft.world.level.Level level, BlockPos pos, @Nullable Direction side) {
        net.neoforged.neoforge.fluids.capability.IFluidHandler handler =
                level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, pos, side);
        if (handler == null) return java.util.List.of();
        java.util.List<com.cinematicchests.client.Tanks.Tank> out = new java.util.ArrayList<>();
        for (int i = 0; i < handler.getTanks(); i++) {
            int capacity = handler.getTankCapacity(i);
            if (capacity <= 0) continue;
            net.neoforged.neoforge.fluids.FluidStack fluid = handler.getFluidInTank(i);
            int tint = fluid.isEmpty() ? -1
                    : net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(fluid.getFluid()).getTintColor(fluid);
            out.add(new com.cinematicchests.client.Tanks.Tank(fluid.getFluid(), fluid.getAmount(), capacity, tint, fluid.getHoverName()));
        }
        return out;
    }

    @Override
    public void clickTank(int containerId, net.minecraft.core.BlockPos pos, int side) {
        PacketDistributor.sendToServer(new com.cinematicchests.TankClickPayload(containerId, pos, side));
    }

    @Override
    public boolean setFilterSlot(AbstractContainerMenu menu, int slot, ItemStack pattern) {
        if (!sophisticated()) {
            return false;
        }
        try {
            SophisticatedFilters.set(menu, slot, pattern);
        } catch (LinkageError e) {
            GuardedRack.fail(e);
            return false;
        }
        PacketDistributor.sendToServer(new SetFilterSlotPayload(menu.containerId, slot, pattern));
        return true;
    }
}
//?}
