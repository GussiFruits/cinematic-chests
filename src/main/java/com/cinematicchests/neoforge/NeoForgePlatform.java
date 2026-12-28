//? if neoforge {
package com.cinematicchests.neoforge;

import com.cinematicchests.platform.Platform;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;

public final class NeoForgePlatform implements Platform {
    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public boolean isDevelopment() {
        return !FMLEnvironment.production;
    }

    @Override
    public boolean isClient() {
        return FMLEnvironment.dist == Dist.CLIENT;
    }

    @Override
    public boolean clickTank(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
                             @javax.annotation.Nullable net.minecraft.core.Direction side) {
        net.minecraft.world.item.ItemStack carried = player.containerMenu.getCarried();
        net.neoforged.neoforge.fluids.capability.IFluidHandler handler = player.level().getCapability(
                net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK, pos, side);
        if (carried.isEmpty() || handler == null) return false;
        net.minecraft.world.item.ItemStack one = carried.copyWithCount(1);
        // a full container pours in; failing that, an empty one is filled
        var result = net.neoforged.neoforge.fluids.FluidUtil.tryEmptyContainer(one, handler, Integer.MAX_VALUE, player, true);
        if (!result.isSuccess()) result = net.neoforged.neoforge.fluids.FluidUtil.tryFillContainer(one, handler, Integer.MAX_VALUE, player, true);
        if (!result.isSuccess()) return false;
        com.cinematicchests.TankClickPayload.giveBack(player, result.getResult());
        return true;
    }
}
//?}
