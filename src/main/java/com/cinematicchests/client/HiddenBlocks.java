package com.cinematicchests.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

/**
 * Blocks a scene draws itself, left out of their chunks meanwhile (an opening backpack's flap), and when each was last drawn.
 * Read from the chunk builder threads, so it names nothing from other mods.
 */
public final class HiddenBlocks {
    private HiddenBlocks() {}

    static final Map<BlockPos, Long> DRAWN = new ConcurrentHashMap<>();

    /** Whether the block at pos is left out of its chunk. */
    public static boolean hidden(BlockPos pos) {
        return !DRAWN.isEmpty() && DRAWN.containsKey(pos);
    }

    /**
     * Whether the block a chunk builder thread is about to draw is left out: for renderers told the block in one call and asked
     * to draw it in the next (Embeddium).
     */
    public static final ThreadLocal<Boolean> SKIP_NEXT = ThreadLocal.withInitial(() -> false);
}
