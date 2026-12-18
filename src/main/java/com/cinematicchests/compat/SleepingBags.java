//? if !fabric {
package com.cinematicchests.compat;

import com.cinematicchests.CinematicChests;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackShapes;

/**
 * A placed Sophisticated backpack's rolled-up sleeping bag: a right-click on it unrolls the bag (Sophisticated's own use of
 * the block), so it is not taken for opening the backpack's scene.
 */
public final class SleepingBags {
    private SleepingBags() {}

    private static Method hits;
    private static boolean lookedUp;

    /** Whether a right-click at {@code hit} on this block lands on a placed backpack's rolled-up sleeping bag. */
    public static boolean hitsRolledBag(BlockState state, BlockPos pos, Vec3 hit) {
        if (!(state.getBlock() instanceof BackpackBlock) || !state.hasProperty(BackpackBlock.SLEEPING_BAG)
                || !state.getValue(BackpackBlock.SLEEPING_BAG)) {
            return false;
        }
        Method method = method();
        if (method == null) return false;
        try {
            return (boolean) method.invoke(null, state.getValue(BackpackBlock.FACING), pos, hit);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Sophisticated's own test of where its sleeping bag is (package-private, so looked up once). */
    private static Method method() {
        if (!lookedUp) {
            lookedUp = true;
            try {
                hits = BackpackShapes.class.getDeclaredMethod("hitsSleepingBag", Direction.class, BlockPos.class, Vec3.class);
                hits.setAccessible(true);
            } catch (ReflectiveOperationException | RuntimeException e) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] can't tell where a backpack's sleeping bag is (Sophisticated Backpacks version?); "
                        + "clicking it opens the backpack");
            }
        }
        return hits;
    }
}
//?}
