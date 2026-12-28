package com.cinematicchests.client;

import com.cinematicchests.StorageBlocks;
import dev.dyslexic.cinematic.api.AddonStations;
import dev.dyslexic.cinematic.api.client.AddonScenes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;

/** Client setup, called by each loader: the key bindings, and one scene factory per registered storage block. */
public final class ChestsClient {
    private ChestsClient() {}

    /** The key bindings to register with the game (Search; Sort only when Inventory Sorter doesn't provide one). */
    public static List<KeyMapping> keys() {
        List<KeyMapping> keys = new ArrayList<>();
        KeyMapping sort = Sorting.createKey();
        if (sort != null) keys.add(sort);
        keys.add(Search.createKey());
        return keys;
    }

    /**
     * Scene ids already given to Cinematic Interactions. It keeps them for the whole game and refuses an id twice, while the
     * server sends the list again on each join and /reload: an id is registered once, and its scene takes the block's
     * current entry when it opens.
     */
    private static final java.util.Set<net.minecraft.resources.ResourceLocation> REGISTERED = new java.util.HashSet<>();

    /** Runs after the stations the server sent are registered ({@link com.cinematicchests.ContainersPayload#apply}). */
    public static void registerScenes() {
        for (StorageBlocks.Entry entry : StorageBlocks.entries()) {
            if (AddonStations.byId(entry.sceneId()) == null || !REGISTERED.add(entry.sceneId())) {
                continue;
            }
            AddonScenes.register(entry.sceneId(), (pos, state, player, side) -> {
                StorageBlocks.Entry current = StorageBlocks.get(state);
                return create(pos, side, state, current != null ? current : entry, player);
            });
        }
    }

    private static <M extends net.minecraft.world.inventory.AbstractContainerMenu> StorageScene<M> create(
            net.minecraft.core.BlockPos pos, net.minecraft.core.Direction side, net.minecraft.world.level.block.state.BlockState state,
            StorageBlocks.Entry entry, net.minecraft.world.entity.player.Player player) {
        @SuppressWarnings("unchecked")
        Class<M> menuClass = (Class<M>) entry.menuClass();
        // a chest above the head is worked from its front, as one with something on top
        return new StorageScene<>(pos, side, state, entry.shape(), menuClass, StorageScene.tooHighForTop(player.level(), pos, player.getY()));
    }
}
