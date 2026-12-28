//? if fabric {
/*package com.cinematicchests.fabric;

import com.cinematicchests.platform.Platform;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricPlatform implements Platform {
    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    public boolean clickTank(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
                             @javax.annotation.Nullable net.minecraft.core.Direction side) {
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> tank =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(player.level(), pos, side);
        if (tank == null || player.containerMenu.getCarried().isEmpty()) return false;
        // the cursor as the container's place: what it becomes (an emptied bucket...) is put back there, or in the inventory
        var cursor = net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerCursor(player, player.containerMenu);
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> held =
                cursor.find(net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM);
        if (held == null) return false;
        boolean filled = false;
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            // a full container pours in; failing that, an empty one is filled
            long moved = net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(held, tank, fluid -> true, Long.MAX_VALUE, transaction);
            if (moved == 0) {
                moved = net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(tank, held, fluid -> true, Long.MAX_VALUE, transaction);
                filled = true;
            }
            if (moved == 0) return false;
            transaction.commit();
        }
        player.level().playSound(null, pos, filled ? net.minecraft.sounds.SoundEvents.BUCKET_FILL : net.minecraft.sounds.SoundEvents.BUCKET_EMPTY,
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        return true;
    }
}
*///?}
