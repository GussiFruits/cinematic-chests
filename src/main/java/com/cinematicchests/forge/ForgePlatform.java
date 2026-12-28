//? if forge {
/*package com.cinematicchests.forge;

import com.cinematicchests.platform.Platform;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class ForgePlatform implements Platform {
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
        net.minecraft.world.level.block.entity.BlockEntity entity = player.level().getBlockEntity(pos);
        if (carried.isEmpty() || entity == null) return false;
        net.minecraftforge.fluids.capability.IFluidHandler handler =
                entity.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER, side).resolve().orElse(null);
        if (handler == null) return false;
        net.minecraft.world.item.ItemStack one = carried.copyWithCount(1);
        // a full container pours in; failing that, an empty one is filled
        var result = net.minecraftforge.fluids.FluidUtil.tryEmptyContainer(one, handler, Integer.MAX_VALUE, player, true);
        if (!result.isSuccess()) result = net.minecraftforge.fluids.FluidUtil.tryFillContainer(one, handler, Integer.MAX_VALUE, player, true);
        if (!result.isSuccess()) return false;
        com.cinematicchests.TankClickPayload.giveBack(player, result.getResult());
        return true;
    }
}
*///?}
