package com.cinematicchests.platform;

import com.cinematicchests.client.UpgradeRack;
import com.mojang.blaze3d.platform.InputConstants;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
//? if !forge {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** The client side's needs from the mod loader: key bindings, packets, and the mods only one loader has (Sophisticated). */
public interface ClientPlatform {
    ClientPlatform INSTANCE =
            //? if fabric {
            /*new com.cinematicchests.fabric.FabricClientPlatform();
            *///?} else if forge {
            /*new com.cinematicchests.forge.ForgeClientPlatform();
            *///?} else {
            new com.cinematicchests.neoforge.NeoForgeClientPlatform();
            //?}

    /** A key binding that only acts in screens (where the scenes are), so it may share a key with an in-game binding. */
    KeyMapping screenKey(String name, InputConstants.Type type, int code, String category);

    /** Whether the binding's modifier key (Ctrl, Shift, Alt, where the loader has them) is held, or it has none. */
    boolean modifierHeld(KeyMapping key);

    /** Whether the binding has a modifier key. */
    boolean hasModifier(KeyMapping key);

    /** The key or button a binding is set to. */
    InputConstants.Key boundKey(KeyMapping key);

    /** The item pick-block gives for a block in the client's level (with the loader's own hooks, where it has them). */
    ItemStack pickItem(BlockState state, BlockPos pos);

    //? if !forge {
    /** Sends a packet to the server, one of this loader's own registered kinds (or another mod's, for that mod). */
    void sendToServer(CustomPacketPayload payload);
    //?}

    /** The upgrade rack of a storage's menu (Sophisticated's), or null when it has none or the mod isn't there. */
    @Nullable
    default UpgradeRack upgradeRack(AbstractContainerMenu menu) {
        return null;
    }

    /**
     * The fluid tanks the block at {@code pos} shows through the loader's fluid handler from {@code side} (null: the block as
     * a whole), as the client knows them; none when it has no fluid handler.
     */
    default java.util.List<com.cinematicchests.client.Tanks.Tank> tanks(net.minecraft.world.level.Level level, BlockPos pos,
                                                                        @Nullable net.minecraft.core.Direction side) {
        return java.util.List.of();
    }

    /** Asks the server to pour the cursor's fluid container into the block's tanks on {@code side} (-1: none), or fill it from them. */
    default void clickTank(int containerId, BlockPos pos, int side) {}

    /** Whether a menu slot is a filter slot (Sophisticated's), which holds a pattern rather than an item. */
    default boolean isFilterSlot(AbstractContainerMenu menu, int index) {
        return false;
    }

    /** Sets (or with an empty stack clears) a filter slot, here and on the server. False when it could not be done. */
    default boolean setFilterSlot(AbstractContainerMenu menu, int slot, ItemStack pattern) {
        return false;
    }
}
