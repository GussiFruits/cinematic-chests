package com.cinematicchests;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/**
 * Sets (or with an empty stack clears) a filter slot of a storage block's open upgrade, from the scene. A filter slot holds only
 * a pattern, not an item, so the mod has its own way of setting one; the server does it through that.
 */
public record SetFilterSlotPayload(int containerId, int slot, ItemStack pattern) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(containerId);
        buf.writeVarInt(slot);
        buf.writeItem(pattern);
    }

    public static SetFilterSlotPayload decode(FriendlyByteBuf buf) {
        return new SetFilterSlotPayload(buf.readVarInt(), buf.readVarInt(), buf.readItem());
    }

    /** Runs on the server thread (registered with consumerMainThread). */
    static void handle(SetFilterSlotPayload payload, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player == null || player.containerMenu.containerId != payload.containerId()
                || !player.containerMenu.stillValid(player) || player.isSpectator()) {
            return;
        }
        if (ModList.get().isLoaded("sophisticatedcore")) {
            try {
                com.cinematicchests.compat.SophisticatedFilters.set(player.containerMenu, payload.slot(), payload.pattern());
            } catch (LinkageError e) {
                // a Sophisticated version this was not built for: the filter is left as it is
                CinematicChests.LOGGER.warn("[Cinematic Chests] could not set a Sophisticated filter slot (version mismatch?)", e);
            }
        }
    }
}
