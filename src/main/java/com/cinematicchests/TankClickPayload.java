package com.cinematicchests;

import com.cinematicchests.platform.Platform;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A click on a storage block's tank gauge in its scene, with a fluid container on the cursor: the server pours the container
 * into that tank, or fills an empty one from it, through the block's fluid access on {@code side} (-1: none given).
 */
public record TankClickPayload(int containerId, BlockPos pos, int side)
        //? if !forge {
        implements net.minecraft.network.protocol.common.custom.CustomPacketPayload
        //?}
{
    //? if !forge {
    public static final Type<TankClickPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, "tank_click"));
    public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, TankClickPayload> STREAM_CODEC =
            net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(TankClickPayload::encode, TankClickPayload::decode);

    @Override
    public Type<TankClickPayload> type() {
        return TYPE;
    }
    //?}

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeBlockPos(pos);
        buf.writeByte(side);
    }

    public static TankClickPayload decode(FriendlyByteBuf buf) {
        return new TankClickPayload(buf.readVarInt(), buf.readBlockPos(), buf.readByte());
    }

    /**
     * One of the cursor's containers was used up and became {@code result} (an emptied bucket, a filled one): the result goes on
     * the cursor when that was the last of them, else into the inventory (or at the player's feet, with no room).
     */
    public static void giveBack(ServerPlayer player, net.minecraft.world.item.ItemStack result) {
        var menu = player.containerMenu;
        net.minecraft.world.item.ItemStack carried = menu.getCarried().copy();
        carried.shrink(1);
        if (carried.isEmpty()) {
            menu.setCarried(result);
            return;
        }
        menu.setCarried(carried);
        // into the inventory, or dropped at the player's feet with no room
        if (result.isEmpty()) return;
        //? if >=26.3 {
        /*player.getInventory().placeItemBackInInventory(result, net.minecraft.util.Prediction.SERVER_ONLY);
        *///?} else {
        player.getInventory().placeItemBackInInventory(result);
        //?}
    }

    /**
     * Server thread. Only for a player at the block with its menu open (the scene's): the block must be a storage block with
     * tanks, near the player, and the menu the one they had open when they clicked.
     */
    public static void handle(TankClickPayload payload, @Nullable ServerPlayer player) {
        if (player == null || player.isSpectator() || player.containerMenu == player.inventoryMenu
                || player.containerMenu.containerId != payload.containerId() || !player.containerMenu.stillValid(player)
                || player.containerMenu.getCarried().isEmpty()) {
            return;
        }
        Level level = player.level();
        BlockPos pos = payload.pos();
        if (!level.isLoaded(pos)) return;
        StorageBlocks.Entry entry = StorageBlocks.get(level.getBlockState(pos));
        if (entry == null || entry.tanks().isEmpty()) return;
        Vec3 at = com.cinematicchests.compat.SubLevels.inWorld(level, Vec3.atCenterOf(pos));
        if (player.distanceToSqr(at) > 8 * 8) return;
        Direction side = payload.side() < 0 || payload.side() > 5 ? null : Direction.from3DDataValue(payload.side());
        try {
            if (Platform.INSTANCE.clickTank(player, pos, side)) {
                player.containerMenu.broadcastChanges();
            }
        } catch (RuntimeException | LinkageError e) {
            // a block whose fluid handling misbehaves: nothing poured, nothing lost
            CinematicChests.LOGGER.warn("[Cinematic Chests] tank click at {} failed", pos, e);
        }
    }
}
