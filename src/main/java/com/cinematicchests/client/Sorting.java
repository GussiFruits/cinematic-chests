package com.cinematicchests.client;

import com.cinematicchests.CinematicChests;
import com.cinematicchests.platform.ClientPlatform;
import com.cinematicchests.platform.Platform;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
//? if forge {
/*import net.minecraftforge.network.simple.SimpleChannel;
*///?} else {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
import net.minecraft.world.inventory.Slot;

/**
 * Sorting a storage from its scene. The key is Inventory Sorter's own "Sort" binding when that mod is installed (so it is
 * rebound in one place, and works the same in the window and the scene); otherwise this add-on's own, middle mouse by default,
 * listed under Cinematic Chests. The sorting itself is another mod's: Inventory Sorter, Quark or Inventory Profiles Next, each
 * reached by name only, so none is ever needed to run or build.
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
    //? if forge {
    /*private static boolean lookedForSorter;
    /^* Inventory Sorter's network channel, which its messages go through on this version. ^/
    @Nullable
    private static SimpleChannel channel;
    *///?} else {
    private static boolean lookedForSorter;
    //?}

    /** This add-on's own key, only when Inventory Sorter isn't there to provide one; else null. */
    @Nullable
    static KeyMapping createKey() {
        if (Platform.INSTANCE.isModLoaded(INVENTORY_SORTER)) {
            return null;
        }
        own = ClientPlatform.INSTANCE.screenKey("key.cinematicchests.sort", InputConstants.Type.MOUSE, InputConstants.MOUSE_BUTTON_MIDDLE,
                "key.categories.cinematicchests");
        return own;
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
        if (key == null || key.isUnbound() || ClientPlatform.INSTANCE.boundKey(key).getType() != type || ClientPlatform.INSTANCE.boundKey(key).getValue() != value) {
            return false;
        }
        return ClientPlatform.INSTANCE.modifierHeld(key);
    }

    /** The key's name for the hint line: "MMB" for middle mouse, as the line says LMB and RMB, else the game's own name. */
    @Nullable
    static Component keyName() {
        KeyMapping key = key();
        if (key == null || key.isUnbound()) {
            return null;
        }
        if (!ClientPlatform.INSTANCE.hasModifier(key) && ClientPlatform.INSTANCE.boundKey(key).getType() == InputConstants.Type.MOUSE
                && ClientPlatform.INSTANCE.boundKey(key).getValue() == InputConstants.MOUSE_BUTTON_MIDDLE) {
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
        //? if forge {
        /*if (!inventorySorterReady() || message == null || channel == null) {
        *///?} else {
        if (!inventorySorterReady() || message == null) {
        //?}
            return false;
        }
        try {
            //? if forge {
            /*channel.sendToServer(message.invoke(sortAction, slot));
            *///?} else {
            ClientPlatform.INSTANCE.sendToServer((CustomPacketPayload) message.invoke(sortAction, slot));
            //?}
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
        if (!Platform.INSTANCE.isModLoaded(INVENTORY_SORTER)) {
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
            //? if forge {
            /*java.lang.reflect.Field field = Class.forName("cpw.mods.inventorysorter.Network").getDeclaredField("channel");
            field.setAccessible(true);
            if (sort != null && field.get(null) instanceof SimpleChannel found) {
                channel = found;
                sortAction = sort;
            *///?} else {
            if (sort != null && CustomPacketPayload.class.isAssignableFrom(msg.getReturnType())) {
                sortAction = sort;
            //?}
                message = msg;
                isActive = active;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] this Inventory Sorter version can't be used from storage scenes", e);
        }
    }

    // ---- Quark -----------------------------------------------------------------------------------------

    private static final String QUARK = "quark";
    @Nullable
    private static java.lang.reflect.Constructor<?> quarkMessage;
    @Nullable
    private static java.lang.reflect.Field quarkChests;
    //? if forge {
    /*private static boolean lookedForQuark;
    /^* Zeta's network handler, Quark's, and its sendToServer: Quark's messages go through Zeta on this version. ^/
    @Nullable
    private static Object quarkNetwork;
    @Nullable
    private static Method quarkSend;
    *///?} else {
    private static boolean lookedForQuark;
    //?}

    /** Whether Quark is installed with its container sorting switched on (its "sort" button in chest windows). */
    static boolean quarkReady() {
        findQuark();
        //? if forge {
        /*if (quarkMessage == null || quarkNetwork == null || quarkSend == null) {
            return false;
        }
        try {
            return quarkChests == null || quarkChests.getBoolean(null);
        *///?} else {
        if (quarkMessage == null) {
            return false;
        }
        try {
            return quarkChests == null || quarkChests.getBoolean(null);
        //?}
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
            //? if forge {
            /*quarkSend.invoke(quarkNetwork, quarkMessage.newInstance(false));
            *///?} else {
            ClientPlatform.INSTANCE.sendToServer((CustomPacketPayload) quarkMessage.newInstance(false));
            //?}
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
        if (!Platform.INSTANCE.isModLoaded(QUARK)) {
            return;
        }
        try {
            Class<?> message = Class.forName("org.violetmoon.quark.base.network.message.SortInventoryMessage");
            //? if forge {
            /*quarkMessage = message.getConstructor(boolean.class);
            Object zeta = Class.forName("org.violetmoon.quark.base.Quark").getField("ZETA").get(null);
            Object network = zeta.getClass().getField("network").get(zeta);
            quarkSend = network.getClass().getMethod("sendToServer", Class.forName("org.violetmoon.zeta.network.IZetaMessage"));
            quarkNetwork = network;
            *///?} else {
            if (CustomPacketPayload.class.isAssignableFrom(message)) {
                quarkMessage = message.getConstructor(boolean.class);
            }
            //?}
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

    // ---- Inventory Profiles Next ------------------------------------------------------------------------

    private static final String IPN = "inventoryprofilesnext";

    /** IPN's inventory actions, its sort, and its "sorting and moving" switch; null until found, or when absent. */
    @Nullable
    private static Object ipnActions;
    @Nullable
    private static Method ipnSort;
    @Nullable
    private static Object ipnSwitch;
    @Nullable
    private static Method ipnSwitchOn;
    private static boolean lookedForIpn;

    /** Whether Inventory Profiles Next is installed with its sorting switched on. */
    static boolean ipnReady() {
        findIpn();
        if (ipnSort == null) {
            return false;
        }
        try {
            return ipnSwitch == null || ipnSwitchOn == null || (boolean) ipnSwitchOn.invoke(ipnSwitch);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }

    /**
     * Asks Inventory Profiles Next to sort the open container's storage side, as its sort button in a chest window does. It
     * sorts with ordinary slot clicks from the client, so it works on whatever menu is open, scene or window, and needs no
     * server support.
     */
    static boolean ipnSort() {
        Minecraft mc = Minecraft.getInstance();
        if (!ipnReady() || mc.player == null) {
            return false;
        }
        try {
            // (menu, unused, sort the player's side instead)
            ipnSort.invoke(ipnActions, mc.player.containerMenu, true, false);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] could not ask Inventory Profiles Next to sort", e);
            return false;
        }
    }

    private static void findIpn() {
        if (lookedForIpn) {
            return;
        }
        lookedForIpn = true;
        if (!Platform.INSTANCE.isModLoaded(IPN)) {
            return;
        }
        try {
            Class<?> actions = Class.forName("org.anti_ad.mc.ipnext.inventory.GeneralInventoryActions");
            ipnActions = actions.getField("INSTANCE").get(null);
            ipnSort = actions.getMethod("doSort", net.minecraft.world.inventory.AbstractContainerMenu.class, boolean.class, boolean.class);
            try {
                Class<?> features = Class.forName("org.anti_ad.mc.ipnext.config.Features");
                Object instance = features.getField("INSTANCE").get(null);
                ipnSwitch = features.getMethod("getENABLE_SORTING_AND_MOVING").invoke(instance);
                ipnSwitchOn = ipnSwitch.getClass().getMethod("getBooleanValue");
            } catch (ReflectiveOperationException e) {
                // another layout: sort whenever the action is there; IPN itself still checks its switch
                ipnSwitch = null;
                ipnSwitchOn = null;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            ipnSort = null;
            CinematicChests.LOGGER.warn("[Cinematic Chests] this Inventory Profiles Next version can't sort from storage scenes", e);
        }
    }

    // ---- any of them -------------------------------------------------------------------------------------

    /** Whether another mod can sort a storage container: Inventory Sorter, Quark or Inventory Profiles Next. */
    static boolean modSorterReady() {
        return inventorySorterReady() || quarkReady() || ipnReady();
    }

    /**
     * Sorts the container {@code slot} belongs to with Inventory Sorter, else Quark, else Inventory Profiles Next (the last two
     * sort the open container's storage side).
     */
    static boolean modSort(Slot slot) {
        if (inventorySorterReady()) return inventorySorterSort(slot);
        if (quarkReady()) return quarkSort();
        return ipnSort();
    }
}
