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
 * Opening a worn or held Sophisticated backpack as a scene: the backpack key (or using the bag in hand) asks the server to set
 * the bag down ({@link PutDown}),
 * and the server answers where it now stands, or that it couldn't be ({@link SetDown}), when the bag opens its normal way.
 * Should its scene then not open (Cinematic Interactions finds it out of reach), the client asks for it back on at once.
 */
public final class BackpackPayloads {
    private BackpackPayloads() {}

    /** {@code back}: the bag set down is not to be opened after all; it goes back on (no answer). {@code hand}: the bag
     * held in that hand ({@link net.minecraft.world.InteractionHand} ordinal), or -1 for the one the backpack key opens. */
    public record PutDown(boolean back, int hand) implements CustomPacketPayload {
        public static final Type<PutDown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, "put_down_backpack"));
        public static final StreamCodec<FriendlyByteBuf, PutDown> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, PutDown::back, ByteBufCodecs.VAR_INT, PutDown::hand, PutDown::new);

        @Override
        public Type<PutDown> type() {
            return TYPE;
        }

        public static void handle(PutDown payload, IPayloadContext context) {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (payload.back()) {
                if (net.neoforged.fml.ModList.get().isLoaded("sophisticatedbackpacks")) com.cinematicchests.compat.WornBackpacks.takeBack(player);
                return;
            }
            BlockPos pos = net.neoforged.fml.ModList.get().isLoaded("sophisticatedbackpacks")
                    ? com.cinematicchests.compat.WornBackpacks.putDown(player, payload.hand()) : null;
            boolean noRoom = pos == null && net.neoforged.fml.ModList.get().isLoaded("sophisticatedbackpacks")
                    && com.cinematicchests.compat.WornBackpacks.noRoom;
            PacketDistributor.sendToPlayer(player, new SetDown(Optional.ofNullable(pos), noRoom));
        }
    }

    /** Where the bag was set down; empty when it wasn't, and then whether that was for want of room. */
    public record SetDown(Optional<BlockPos> pos, boolean noRoom) implements CustomPacketPayload {
        public static final Type<SetDown> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, "backpack_set_down"));
        public static final StreamCodec<FriendlyByteBuf, SetDown> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SetDown::pos, ByteBufCodecs.BOOL, SetDown::noRoom, SetDown::new);

        @Override
        public Type<SetDown> type() {
            return TYPE;
        }

        public static void handle(SetDown payload, IPayloadContext context) {
            com.cinematicchests.client.WornBackpackClient.setDown(payload.pos().orElse(null), payload.noRoom());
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
 * Opening a worn or held Sophisticated backpack as a scene: the backpack key (or using the bag in hand) asks the server to set
 * the bag down ({@link PutDown}),
 * and the server answers where it now stands, or that it couldn't be ({@link SetDown}), when the bag opens its normal way.
 * Should its scene then not open (Cinematic Interactions finds it out of reach), the client asks for it back on at once.
 ^/
public final class BackpackPayloads {
    private BackpackPayloads() {}

    /^* {@code back}: the bag set down is not to be opened after all; it goes back on (no answer). {@code hand}: the bag
     * held in that hand ({@link net.minecraft.world.InteractionHand} ordinal), or -1 for the one the backpack key opens. ^/
    public record PutDown(boolean back, int hand) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(back);
            buf.writeVarInt(hand);
        }

        public static PutDown decode(FriendlyByteBuf buf) {
            return new PutDown(buf.readBoolean(), buf.readVarInt());
        }

        public static void handle(PutDown payload, Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player == null) return;
            if (payload.back()) {
                if (ModList.get().isLoaded("sophisticatedbackpacks")) com.cinematicchests.compat.WornBackpacks.takeBack(player);
                return;
            }
            boolean loaded = ModList.get().isLoaded("sophisticatedbackpacks");
            BlockPos pos = loaded ? com.cinematicchests.compat.WornBackpacks.putDown(player, payload.hand()) : null;
            boolean noRoom = pos == null && loaded && com.cinematicchests.compat.WornBackpacks.noRoom;
            com.cinematicchests.forge.CinematicChestsForge.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SetDown(pos, noRoom));
        }
    }

    /^* Where the bag was set down; null when it wasn't, and then whether that was for want of room. ^/
    public record SetDown(BlockPos pos, boolean noRoom) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(pos != null);
            if (pos != null) buf.writeBlockPos(pos);
            buf.writeBoolean(noRoom);
        }

        public static SetDown decode(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBoolean() ? buf.readBlockPos() : null;
            return new SetDown(pos, buf.readBoolean());
        }

        public static void handle(SetDown payload, Supplier<NetworkEvent.Context> context) {
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.cinematicchests.client.WornBackpackClient.setDown(payload.pos(), payload.noRoom()));
        }
    }
}
*///?}
