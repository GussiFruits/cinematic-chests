package com.cinematicchests;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * The server's list of storage blocks ({@link StorageBlocks.Synced}), sent to each player as they join and to everyone after a
 * {@code /reload}: the client registers exactly these.
 */
public record ContainersPayload(List<StorageBlocks.Synced> entries)
        //? if !forge {
        implements net.minecraft.network.protocol.common.custom.CustomPacketPayload
        //?}
{
    //? if !forge {
    public static final Type<ContainersPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, "containers"));
    public static final net.minecraft.network.codec.StreamCodec<FriendlyByteBuf, ContainersPayload> STREAM_CODEC =
            net.minecraft.network.protocol.common.custom.CustomPacketPayload.codec(ContainersPayload::encode, ContainersPayload::decode);

    @Override
    public Type<ContainersPayload> type() {
        return TYPE;
    }
    //?}

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entries.size());
        for (StorageBlocks.Synced entry : entries) {
            buf.writeResourceLocation(entry.block());
            buf.writeEnum(entry.shape());
            buf.writeBoolean(entry.vanilla());
            buf.writeByte(entry.turn());
            buf.writeByte(entry.itemTurn());
            buf.writeUtf(entry.source());
            buf.writeUtf(entry.slots());
            buf.writeUtf(entry.tanks());
        }
    }

    public static ContainersPayload decode(FriendlyByteBuf buf) {
        int size = buf.readVarInt();
        List<StorageBlocks.Synced> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new StorageBlocks.Synced(buf.readResourceLocation(), buf.readEnum(Storage.class), buf.readBoolean(),
                    buf.readByte(), buf.readByte(), buf.readUtf(), buf.readUtf(), buf.readUtf()));
        }
        return new ContainersPayload(entries);
    }

    /** Client, on the main thread: registers the list and the scenes for it. */
    public void apply() {
        StorageBlocks.accept(entries);
        com.cinematicchests.client.ChestsClient.registerScenes();
    }
}
