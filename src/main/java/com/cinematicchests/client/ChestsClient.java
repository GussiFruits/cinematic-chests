package com.cinematicchests.client;

import com.cinematicchests.StorageBlocks;
import dev.dyslexic.cinematic.api.AddonStations;
import dev.dyslexic.cinematic.api.client.AddonScenes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client setup: one scene factory per registered storage block. Runs after the common setup registered the stations. */
public final class ChestsClient {
    private ChestsClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ChestsClient::registerScenes));
        modBus.addListener(Sorting::registerKey);
        modBus.addListener(Search::registerKey);
    }

    private static void registerScenes() {
        for (StorageBlocks.Entry entry : StorageBlocks.entries()) {
            if (AddonStations.byId(entry.sceneId()) == null) {
                continue;
            }
            AddonScenes.register(entry.sceneId(), (pos, state, player, side) -> create(pos, side, state, entry, player));
        }
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu> StorageScene<M> create(
            net.minecraft.core.BlockPos pos, net.minecraft.core.Direction side, net.minecraft.world.level.block.state.BlockState state,
            StorageBlocks.Entry entry, net.minecraft.world.entity.player.Player player) {
        @SuppressWarnings("unchecked")
        Class<M> menuClass = (Class<M>) entry.menuClass();
        // a chest above the head is worked from its front, as one with something on top
        return new StorageScene<>(pos, side, state, entry.shape(), menuClass, StorageScene.tooHighForTop(pos, player.getY()));
    }
}
