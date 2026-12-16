//? if !fabric {
package com.cinematicchests.compat;

import com.cinematicchests.CinematicChests;
import dev.dyslexic.cinematic.station.Sessions;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlockEntity;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackPickupSlot;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContainer;
import net.p3pp3rf1y.sophisticatedbackpacks.common.gui.BackpackContext;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;

/**
 * Server side of opening a worn Sophisticated backpack as a scene: the backpack key takes the bag off the player's back (or
 * wherever Sophisticated finds it: inventory, Curios) and sets it down on the ground in front of them as a placed backpack,
 * which is then worked like any placed one. Once the player is done with it, it goes back where it came from.
 * <p>
 * The bag is only ever in one place: taken out of its slot before the block is set, and out of the block (whose removal drops
 * nothing) before it goes back. Should anything go wrong in between (a crash, a death), the bag is left standing on the
 * ground, where it can be picked up as any placed backpack, and Sophisticated's own pick-up puts it back in its slot.
 */
public final class WornBackpacks {
    private WornBackpacks() {}

    /** A bag set down, until it is picked back up. */
    private static final class Down {
        final ResourceKey<Level> level;
        final BlockPos pos;
        final BackpackPickupSlot from;
        int age;
        int idle;
        boolean used;

        Down(ResourceKey<Level> level, BlockPos pos, BackpackPickupSlot from) {
            this.level = level;
            this.pos = pos;
            this.from = from;
        }
    }

    /** Ticks a bag waits to be opened (the walk up to it, a slow connection) before it is picked back up. */
    private static final int OPEN_WAIT = 100;
    /** Ticks after the player is done with it: the camera pulls back before the bag goes. */
    private static final int AFTER_USE = 6;

    private static final Map<UUID, Down> DOWN = new HashMap<>();

    /** Sets the player's backpack down in front of them; where, or null when it can't be (no bag, no room). */
    @Nullable
    public static BlockPos putDown(ServerPlayer player) {
        if (DOWN.containsKey(player.getUUID()) || !player.isAlive() || player.isSpectator() || !player.onGround()
                || !player.mayBuild() || Sessions.get(player) != null) {
            return null;
        }
        ServerLevel level = player.serverLevel();
        Direction facing = player.getDirection();
        BlockPos pos = player.blockPosition().relative(facing);
        BlockPos below = pos.below();
        if (!level.getBlockState(pos).canBeReplaced() || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                || !level.mayInteract(player, pos)) {
            return null;
        }
        // the first backpack Sophisticated's own key would open
        ItemStack[] found = {ItemStack.EMPTY};
        String[] where = new String[2];
        int[] slot = {-1};
        PlayerInventoryProvider.get().runOnBackpacks(player, (stack, handlerName, identifier, index) -> {
            if (!(stack.getItem() instanceof BackpackItem)) return false;
            found[0] = stack;
            where[0] = handlerName;
            where[1] = identifier;
            slot[0] = index;
            return true;
        });
        ItemStack worn = found[0];
        if (worn.isEmpty() || !(worn.getItem() instanceof BackpackItem item)) {
            return null;
        }
        // facing the player, as a backpack placed by hand does
        BlockState state = item.getBlock().defaultBlockState().setValue(BackpackBlock.FACING, facing.getOpposite());
        if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
        }
        if (!level.isUnobstructed(state, pos, CollisionContext.empty())) {
            return null;
        }
        var handler = PlayerInventoryProvider.get().getPlayerInventoryHandler(where[0]).orElse(null);
        if (handler == null) {
            return null;
        }
        // out of its slot first; a slot that hands out copies (and so keeps the bag) is left alone
        ItemStack bag = worn.copy();
        int count = worn.getCount();
        worn.setCount(0);
        if (!handler.getStackInSlot(player, where[1], slot[0]).isEmpty()) {
            worn.setCount(count);
            return null;
        }
        if (!level.setBlock(pos, state, 3) || !(level.getBlockEntity(pos) instanceof BackpackBlockEntity entity)) {
            if (level.getBlockState(pos).is(state.getBlock())) level.removeBlock(pos, false);
            giveBack(player, handler, where[1], slot[0], bag);
            return null;
        }
        BackpackPickupSlot from = new BackpackPickupSlot(player.getUUID(), where[0], where[1], slot[0]);
        entity.setBackpack(bag);
        // picked up by hand (sneak, empty hand), it goes back to the same slot
        entity.setPickupReturnSlot(from);
        entity.refreshRenderState();
        level.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8f, 0.9f);
        DOWN.put(player.getUUID(), new Down(level.dimension(), pos.immutable(), from));
        return pos;
    }

    /** Every server tick, for every player: picks a bag back up once its player is done with it. */
    public static void tick(ServerPlayer player) {
        Down down = DOWN.get(player.getUUID());
        if (down == null) return;
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(down.level)) {
            pickUp(player, down);
            return;
        }
        if (!(level.getBlockState(down.pos).getBlock() instanceof BackpackBlock)) {
            // picked up by hand, or broken: it went wherever that sent it
            DOWN.remove(player.getUUID());
            return;
        }
        down.age++;
        if (inUse(player, down.pos)) {
            down.used = true;
            down.idle = 0;
        } else if (down.used ? ++down.idle > AFTER_USE : down.age > OPEN_WAIT) {
            pickUp(player, down);
        }
    }

    /** Leaving the game: the bag goes back on, so it is not left behind in the world. */
    public static void loggedOut(ServerPlayer player) {
        Down down = DOWN.get(player.getUUID());
        if (down != null) pickUp(player, down);
    }

    /** Dying: the bag stays on the ground where it was set down (and is not lost with the rest of the inventory). */
    public static void died(ServerPlayer player) {
        DOWN.remove(player.getUUID());
    }

    /** The server stopping: every bag goes back on. */
    public static void stopping(Iterable<ServerPlayer> players) {
        for (ServerPlayer player : players) loggedOut(player);
        DOWN.clear();
    }

    /** Worked as a scene, or open in its window. */
    private static boolean inUse(ServerPlayer player, BlockPos pos) {
        Sessions.Session session = Sessions.get(player);
        if (session != null && pos.equals(session.pos())) return true;
        return player.containerMenu instanceof BackpackContainer menu
                && menu.getBackpackContext() instanceof BackpackContext.Block block && pos.equals(block.getBackpackPosition(player));
    }

    private static void pickUp(ServerPlayer player, Down down) {
        DOWN.remove(player.getUUID());
        ServerLevel level = player.server.getLevel(down.level);
        if (level == null || !(level.getBlockEntity(down.pos) instanceof BackpackBlockEntity entity)) return;
        ItemStack bag = entity.getBackpackWrapper().getBackpack().copy();
        if (bag.isEmpty()) return;
        if (player.containerMenu instanceof BackpackContainer) player.closeContainer();
        // out of the world first (removing a placed backpack drops nothing), then back where it came from
        level.removeBlock(down.pos, false);
        level.playSound(null, down.pos, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8f, 1.0f);
        var handler = PlayerInventoryProvider.get().getPlayerInventoryHandler(down.from.inventory()).orElse(null);
        giveBack(player, handler, down.from.identifier(), down.from.slot(), bag);
    }

    private static void giveBack(ServerPlayer player, @Nullable Object handler, String identifier, int slot, ItemStack bag) {
        if (handler instanceof net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryHandler inventory
                && inventory.tryInsertIntoEmptySlot(player, identifier, slot, bag)) {
            return;
        }
        if (!player.getInventory().add(bag)) {
            player.drop(bag, false);
            CinematicChests.LOGGER.info("[Cinematic Chests] {}'s backpack had no room to go back to; dropped at their feet", player.getName().getString());
        }
    }
}
//?}
