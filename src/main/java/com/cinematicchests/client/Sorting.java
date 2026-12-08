package com.cinematicchests.client;

import com.cinematicchests.CinematicChests;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.network.simple.SimpleChannel;
import org.lwjgl.glfw.GLFW;

/**
 * Sorting a storage from its scene. The key is Inventory Sorter's own "Sort" binding when that mod is installed (so it is
 * rebound in one place, and works the same in the window and the scene); otherwise this add-on's own, middle mouse by default,
 * listed under Cinematic Chests. Inventory Sorter is reached by name only, so it is never needed to run or build.
 */
public final class Sorting {
    private Sorting() {}

    private static final String INVENTORY_SORTER = "inventorysorter";
    private static final String THEIR_KEY = "key.inventorysorter.sort";

    @Nullable
    private static KeyMapping own;
    @Nullable
    private static KeyMapping theirs;
    private static boolean lookedForTheirs;

    /** Inventory Sorter's sort action, its message for a slot and whether it is switched on; null until found, or when absent. */
    @Nullable
    private static Object sortAction;
    @Nullable
    private static Method message;
    @Nullable
    private static Method isActive;
    /** Inventory Sorter's network channel, which its messages go through. */
    @Nullable
    private static SimpleChannel channel;
    private static boolean lookedForSorter;

    /** Registers this add-on's own key, only when Inventory Sorter isn't there to provide one. */
    static void registerKey(RegisterKeyMappingsEvent event) {
        if (ModList.get().isLoaded(INVENTORY_SORTER)) {
            return;
        }
        own = new KeyMapping("key.cinematicchests.sort", KeyConflictContext.GUI, InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE,
                "key.categories.cinematicchests");
        event.register(own);
    }

    /** The sort key in use, or null when there is none (Inventory Sorter installed but its key not found). */
    @Nullable
    static KeyMapping key() {
        if (own != null) {
            return own;
        }
        if (!lookedForTheirs) {
            lookedForTheirs = true;
            for (KeyMapping mapping : Minecraft.getInstance().options.keyMappings) {
                if (THEIR_KEY.equals(mapping.getName())) {
                    theirs = mapping;
                }
            }
        }
        return theirs;
    }

    /** Whether a mouse button pressed in a scene is the sort key. */
    static boolean isSortButton(int button) {
        return matches(InputConstants.Type.MOUSE, button);
    }

    /** Whether a keyboard key pressed in a scene is the sort key. */
    static boolean isSortKey(int key) {
        return matches(InputConstants.Type.KEYSYM, key);
    }

    private static boolean matches(InputConstants.Type type, int value) {
        KeyMapping key = key();
        if (key == null || key.isUnbound() || key.getKey().getType() != type || key.getKey().getValue() != value) {
            return false;
        }
        KeyModifier modifier = key.getKeyModifier();
        return modifier == KeyModifier.NONE || modifier.isActive(KeyConflictContext.GUI);
    }

    /** The key's name for the hint line: "MMB" for middle mouse, as the line says LMB and RMB, else the game's own name. */
    @Nullable
    static Component keyName() {
        KeyMapping key = key();
        if (key == null || key.isUnbound()) {
            return null;
        }
        if (key.getKeyModifier() == KeyModifier.NONE && key.getKey().getType() == InputConstants.Type.MOUSE
                && key.getKey().getValue() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
            return Component.literal("MMB");
        }
        return key.getTranslatedKeyMessage();
    }

    /** Whether Inventory Sorter is installed and its sorting switched on. */
    static boolean inventorySorterReady() {
        findSorter();
        if (sortAction == null || isActive == null) {
            return false;
        }
        try {
            return (boolean) isActive.invoke(sortAction);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Asks Inventory Sorter to sort the container {@code slot} belongs to, as its key does over that slot in the window. */
    static boolean inventorySorterSort(Slot slot) {
        if (!inventorySorterReady() || message == null || channel == null) {
            return false;
        }
        try {
            channel.sendToServer(message.invoke(sortAction, slot));
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] could not ask Inventory Sorter to sort", e);
            return false;
        }
    }

    private static void findSorter() {
        if (lookedForSorter) {
            return;
        }
        lookedForSorter = true;
        if (!ModList.get().isLoaded(INVENTORY_SORTER)) {
            return;
        }
        try {
            Class<?> action = Class.forName("cpw.mods.inventorysorter.Action");
            Object sort = null;
            for (Object constant : action.getEnumConstants()) {
                if ("SORT".equals(((Enum<?>) constant).name())) sort = constant;
            }
            Method msg = action.getMethod("message", Slot.class);
            Method active = action.getMethod("isActive");
            java.lang.reflect.Field field = Class.forName("cpw.mods.inventorysorter.Network").getDeclaredField("channel");
            field.setAccessible(true);
            if (sort != null && field.get(null) instanceof SimpleChannel found) {
                sortAction = sort;
                message = msg;
                isActive = active;
                channel = found;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] this Inventory Sorter version can't be used from storage scenes", e);
        }
    }

    // ---- Quark -----------------------------------------------------------------------------------------

    private static final String QUARK = "quark";
    @Nullable
    private static java.lang.reflect.Constructor<?> quarkMessage;
    /** Zeta's network handler, Quark's, and its sendToServer: Quark's messages go through Zeta on this version. */
    @Nullable
    private static Object quarkNetwork;
    @Nullable
    private static Method quarkSend;
    @Nullable
    private static java.lang.reflect.Field quarkChests;
    private static boolean lookedForQuark;

    /** Whether Quark is installed with its container sorting switched on (its "sort" button in chest windows). */
    static boolean quarkReady() {
        findQuark();
        if (quarkMessage == null || quarkNetwork == null || quarkSend == null) {
            return false;
        }
        try {
            return quarkChests == null || quarkChests.getBoolean(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Asks Quark to sort the open container, as its sort button in a chest window does. */
    static boolean quarkSort() {
        if (!quarkReady()) {
            return false;
        }
        try {
            quarkSend.invoke(quarkNetwork, quarkMessage.newInstance(false));
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] could not ask Quark to sort", e);
            return false;
        }
    }

    private static void findQuark() {
        if (lookedForQuark) {
            return;
        }
        lookedForQuark = true;
        if (!ModList.get().isLoaded(QUARK)) {
            return;
        }
        try {
            Class<?> message = Class.forName("org.violetmoon.quark.base.network.message.SortInventoryMessage");
            Object zeta = Class.forName("org.violetmoon.quark.base.Quark").getField("ZETA").get(null);
            Object network = zeta.getClass().getField("network").get(zeta);
            quarkSend = network.getClass().getMethod("sendToServer", Class.forName("org.violetmoon.zeta.network.IZetaMessage"));
            quarkNetwork = network;
            quarkMessage = message.getConstructor(boolean.class);
            try {
                quarkChests = Class.forName("org.violetmoon.quark.content.management.module.InventorySortingModule").getField("enableChests");
            } catch (ReflectiveOperationException e) {
                // an older or newer layout: sort whenever the message is there; Quark itself still checks its module
                quarkChests = null;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] this Quark version can't sort from storage scenes", e);
        }
    }

    // ---- either --------------------------------------------------------------------------------------

    /** Whether another mod can sort a storage container: Inventory Sorter, else Quark. */
    static boolean modSorterReady() {
        return inventorySorterReady() || quarkReady();
    }

    /** Sorts the container {@code slot} belongs to with Inventory Sorter, else Quark (which sorts the open container). */
    static boolean modSort(Slot slot) {
        return inventorySorterReady() ? inventorySorterSort(slot) : quarkSort();
    }
}
