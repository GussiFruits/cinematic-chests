//? if neoforge {
package com.cinematicchests;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Opening a worn Sophisticated backpack as a scene: the backpack key asks the server to set the bag down ({@link PutDown}),
 * and the server answers where it now stands, or that it couldn't be ({@link SetDown}), when the bag opens its normal way.
 */
public final class BackpackPayloads {
    private BackpackPayloads() {}

    public record PutDown() implements CustomPacketPayload {
        public static final Type<PutDown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, "put_down_backpack"));
        public static final StreamCodec<FriendlyByteBuf, PutDown> STREAM_CODEC = StreamCodec.unit(new PutDown());

        @Override
        public Type<PutDown> type() {
            return TYPE;
        }

        public static void handle(PutDown payload, IPayloadContext context) {
            if (!(context.player() instanceof ServerPlayer player)) return;
            BlockPos pos = net.neoforged.fml.ModList.get().isLoaded("sophisticatedbackpacks")
                    ? com.cinematicchests.compat.WornBackpacks.putDown(player) : null;
            PacketDistributor.sendToPlayer(player, new SetDown(Optional.ofNullable(pos)));
        }
    }

    /** Where the bag was set down; empty when it wasn't. */
    public record SetDown(Optional<BlockPos> pos) implements CustomPacketPayload {
        public static final Type<SetDown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, "backpack_set_down"));
        public static final StreamCodec<FriendlyByteBuf, SetDown> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SetDown::pos, SetDown::new);

        @Override
        public Type<SetDown> type() {
            return TYPE;
        }

        public static void handle(SetDown payload, IPayloadContext context) {
            com.cinematicchests.client.WornBackpackClient.setDown(payload.pos().orElse(null));
        }
    }
}
//?} else if forge {
/*package com.cinematicchests;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

/^*
 * Opening a worn Sophisticated backpack as a scene: the backpack key asks the server to set the bag down ({@link PutDown}),
 * and the server answers where it now stands, or that it couldn't be ({@link SetDown}), when the bag opens its normal way.
 ^/
public final class BackpackPayloads {
    private BackpackPayloads() {}

    public record PutDown() {
        public void encode(FriendlyByteBuf buf) {}

        public static PutDown decode(FriendlyByteBuf buf) {
            return new PutDown();
        }

        public static void handle(PutDown payload, Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            BlockPos pos = ModList.get().isLoaded("sophisticatedbackpacks") ? com.cinematicchests.compat.WornBackpacks.putDown(player) : null;
            com.cinematicchests.forge.CinematicChestsForge.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SetDown(pos));
        }
    }

    /^* Where the bag was set down; null when it wasn't. ^/
    public record SetDown(BlockPos pos) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(pos != null);
            if (pos != null) buf.writeBlockPos(pos);
        }

        public static SetDown decode(FriendlyByteBuf buf) {
            return new SetDown(buf.readBoolean() ? buf.readBlockPos() : null);
        }

        public static void handle(SetDown payload, Supplier<NetworkEvent.Context> context) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.cinematicchests.client.WornBackpackClient.setDown(payload.pos()));
        }
    }
}
*///?}
