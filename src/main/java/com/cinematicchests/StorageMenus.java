package com.cinematicchests;

import com.cinematicchests.mixin.ShulkerBoxBlockInvoker;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Server side: opening a storage block's menu, under the same rules as a right-click on it. */
public final class StorageMenus {
    private StorageMenus() {}

    private static final Component ENDER_CHEST_TITLE = Component.translatable("container.enderchest");

    /**
     * A modded block: runs its own right-click, as if the player had used its {@code face} with an empty hand, so its mod opens
     * the menu its own way (with whatever extra data its screen needs) and applies its own rules and statistics.
     */
    public static void useBlock(ServerPlayer player, BlockPos pos, Direction face) {
        Level level = player.level();
        BlockState state = level.getBlockState(pos);
        //? if >=1.21.11 {
        /*Vec3 at = Vec3.atCenterOf(pos).add(face.getUnitVec3().scale(0.5));
        *///?} else {
        Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        //?}
        BlockHitResult hit = new BlockHitResult(at, face, pos, false);
        // never a sneak-click, though the player may be crouched (a scene on low storage crouches them, and moving over keeps
        // it): sneaking with an empty hand, a placed backpack is picked up rather than opened. Put back before the flag is
        // sent anywhere, at the tick's end.
        boolean sneaking = player.isShiftKeyDown();
        player.setShiftKeyDown(false);
        try {
            use(player, level, state, hit);
        } finally {
            player.setShiftKeyDown(sneaking);
        }
    }

    private static void use(ServerPlayer player, Level level, BlockState state, BlockHitResult hit) {
        // as vanilla does: the block's use with what is in the hand (here nothing) comes first, and its empty-hand use only if
        // that passes. Some blocks (Macaw's furniture) open their storage only from the first.
        //? if >=1.21.11 {
        /*if (state.useItemOn(ItemStack.EMPTY, level, player, InteractionHand.MAIN_HAND, hit)
                instanceof net.minecraft.world.InteractionResult.TryEmptyHandInteraction) {
            state.useWithoutItem(level, player, hit);
        }
        *///?} else if >=1.20.5 {
        if (state.useItemOn(ItemStack.EMPTY, level, player, InteractionHand.MAIN_HAND, hit)
                == net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            state.useWithoutItem(level, player, hit);
        }
        //?} else {
        /*// before 1.20.5 one use covers both, with what is really in the hand: emptied for the call, as above (Macaw's furniture
        // passes when you hold its own item, to let you place another)
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        try {
            state.use(level, player, InteractionHand.MAIN_HAND, hit);
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
        }
        *///?}
    }

    /** The horizontal face of the block that looks at the player. */
    public static Direction faceToward(ServerPlayer player, BlockPos pos) {
        Vec3 off = player.position().subtract(Vec3.atCenterOf(pos));
        //? if >=1.21.11 {
        /*return Direction.getApproximateNearest(off.x, 0, off.z);
        *///?} else {
        return Direction.getNearest(off.x, 0, off.z);
        //?}
    }

    /**
     * Shift-clicking a slot of the player's inventory into the storage, in its scene. Cinematic Interactions' own takes the move
     * back when none of the menu's slots outside the player's inventory changed (so it never just shuffles the inventory). A
     * mod that keeps some slots out of that list (Sophisticated Core's upgrade slots) loses nothing that way, and the player
     * kept a copy of what went into them. Here the move is only taken back when the player's inventory still holds as many
     * items as before: when something left it, it went into the storage.
     */
    public static void quickMove(ServerPlayer player, dev.dyslexic.cinematic.station.Sessions.Session session, int inventorySlot) {
        AbstractContainerMenu menu = player.containerMenu;
        if (!dev.dyslexic.cinematic.station.MenuActions.isOpen(session, menu) || !menu.stillValid(player) || player.isSpectator()) {
            return;
        }
        Inventory inventory = player.getInventory();
        int index = -1;
        for (int i = 0; i < menu.slots.size(); i++) {
            if (menu.slots.get(i).container == inventory && menu.slots.get(i).getContainerSlot() == inventorySlot) {
                index = i;
                break;
            }
        }
        if (index < 0 || !menu.getSlot(index).hasItem()) {
            return;
        }
        java.util.List<ItemStack> before = new java.util.ArrayList<>(menu.slots.size());
        for (net.minecraft.world.inventory.Slot slot : menu.slots) before.add(slot.getItem().copy());
        int held = inventoryCount(menu, inventory);
        //? if >=26.1 {
        /*menu.clicked(index, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
        *///?} else {
        menu.clicked(index, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        //?}
        if (inventoryCount(menu, inventory) >= held) {
            // nothing left the inventory: at most a shuffle within it, which is put back
            for (int i = 0; i < menu.slots.size(); i++) {
                net.minecraft.world.inventory.Slot slot = menu.slots.get(i);
                if (slot.container == inventory && !ItemStack.matches(before.get(i), slot.getItem())) slot.set(before.get(i));
            }
        }
        menu.broadcastChanges();
    }

    /** How many items the player's inventory slots of the menu hold. */
    private static int inventoryCount(AbstractContainerMenu menu, Inventory inventory) {
        int count = 0;
        for (net.minecraft.world.inventory.Slot slot : menu.slots) {
            if (slot.container == inventory) count += slot.getItem().getCount();
        }
        return count;
    }

    /** A vanilla block's menu, or null when vanilla would not open it now (a cat on the chest, no room for a lid). */
    @Nullable
    public static MenuProvider provider(ServerPlayer player, BlockPos pos) {
        Level level = player.level();
        BlockState state = level.getBlockState(pos);
        StorageBlocks.Entry entry = StorageBlocks.get(state);
        if (entry == null || !entry.vanilla()) {
            return null;
        }
        MenuProvider inner;
        switch (entry.shape()) {
            case ENDER_CHEST -> {
                PlayerEnderChestContainer ender = player.getEnderChestInventory();
                BlockPos above = pos.above();
                if (ender == null || !(level.getBlockEntity(pos) instanceof EnderChestBlockEntity chest)
                        || level.getBlockState(above).isRedstoneConductor(level, above)) {
                    return null;
                }
                // makes the lid open for onlookers and ties the menu's reach to this chest
                ender.setActiveChest(chest);
                inner = new net.minecraft.world.SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, ender), ENDER_CHEST_TITLE);
            }
            case SHULKER_BOX -> {
                if (!(level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity box)
                        || !ShulkerBoxBlockInvoker.cinematicchests$canOpen(state, level, pos, box)) {
                    return null;
                }
                inner = box;
            }
            default -> inner = state.getMenuProvider(level, pos);
        }
        return inner == null ? null : new Counted(inner, stat(state, entry.shape()));
    }

    private static ResourceLocation stat(BlockState state, Storage shape) {
        return switch (shape) {
            case ENDER_CHEST -> Stats.OPEN_ENDERCHEST;
            case BARREL -> Stats.OPEN_BARREL;
            case SHULKER_BOX -> Stats.OPEN_SHULKER_BOX;
            default -> state.is(Blocks.TRAPPED_CHEST) ? Stats.TRIGGER_TRAPPED_CHEST : Stats.OPEN_CHEST;
        };
    }

    /** Opens the real menu; once it is actually open, counts the statistic and angers nearby piglins, as vanilla does. */
    private record Counted(MenuProvider inner, ResourceLocation stat) implements MenuProvider {
        @Override
        public Component getDisplayName() {
            return inner.getDisplayName();
        }

        @Nullable
        @Override
        public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
            AbstractContainerMenu menu = inner.createMenu(id, inventory, player);
            if (menu != null) {
                player.awardStat(stat);
                //? if >=1.21.11 {
                /*if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                    PiglinAi.angerNearbyPiglins(serverLevel, player, true);
                }
                *///?} else {
                PiglinAi.angerNearbyPiglins(player, true);
                //?}
            }
            return menu;
        }
    }
}
