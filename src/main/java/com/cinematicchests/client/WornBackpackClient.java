//? if !fabric {
package com.cinematicchests.client;

import com.cinematicchests.BackpackPayloads;
import com.cinematicchests.ChestConfig;
import dev.dyslexic.cinematic.client.Scene;
import dev.dyslexic.cinematic.station.StationKind;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.client.KeybindHandler;

/**
 * Client side of opening a worn or held Sophisticated backpack as a scene. Sophisticated reads its backpack key once a tick, after the
 * tick; a press is taken here first, outside any screen, and the server asked to set the bag down. Once the placed bag has
 * reached this client, it is opened as a scene like any placed backpack. When there is no room around the player, they are told so; when it
 * can't be set down for another reason (no building here, no bag), the bag opens its normal way instead, as the key would have.
 */
public final class WornBackpackClient {
    private WornBackpackClient() {}

    /** Ticks to wait for the server's answer, then for the placed bag to arrive. */
    private static final int WAIT = 40;

    private static int asked = -1;
    /** The hand whose bag was asked to be set down; null for the backpack key's. */
    @Nullable
    private static InteractionHand askedHand;
    /** Using a held bag over again, its normal way: not taken by {@link #useInHand}. */
    private static boolean replaying;
    @Nullable
    private static BlockPos coming;
    private static int comingFor;

    /** At the start of every client tick. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            BagFlap.clear();
            asked = -1;
            coming = null;
            return;
        }
        if (asked >= 0 && ++asked > WAIT) {
            asked = -1;
            askedHand = null;
        }
        if (coming != null) {
            if (minecraft.level.getBlockState(coming).getBlock() instanceof BackpackBlock) {
                BlockPos at = coming;
                coming = null;
                if (!Scene.active()) {
                    StorageScene.setDownHere = at;
                    // a reason is only given when the scene is turned down, not when it is put off (another scene closing)
                    Scene.refused = "";
                    try {
                        Scene.begin(at, StationKind.ADDON);
                    } finally {
                        StorageScene.setDownHere = null;
                    }
                    if (!Scene.active() && Scene.refused != null && !Scene.refused.isEmpty()) {
                        // Cinematic Interactions turned it down (out of reach, and said so): the bag goes back on rather than
                        // waiting there. Had it opened the bag's window instead, that is on its way first and keeps the bag down.
                        send(new BackpackPayloads.PutDown(true, -1));
                    }
                }
            } else if (++comingFor > WAIT) {
                // never arrived: the server picks it back up on its own
                coming = null;
            }
        }
        if (minecraft.screen != null || !ChestConfig.wornBackpacks()) return;
        KeyMapping key = KeybindHandler.BACKPACK_OPEN_KEYBIND;
        if (Scene.active()) {
            // a scene is open (most likely the bag's own): presses go nowhere, rather than opening a window over it
            while (key.consumeClick()) {}
            return;
        }
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;
        // in mid-air (a jump, a fall, flying) the bag stays shut: it can only be set down on the ground
        if (!pressed || asked >= 0 || coming != null) return;
        if (airborne(minecraft.player)) {
            minecraft.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("cinematicchests.backpack.airborne"), false);
            return;
        }
        asked = 0;
        askedHand = null;
        send(new BackpackPayloads.PutDown(false, -1));
    }

    /**
     * Using a backpack held in hand (in the air, or on a block that did nothing with it), from
     * {@link com.cinematicchests.mixin.MultiPlayerGameModeMixin}: whether that is taken here (the bag set down and opened as a
     * scene, or the player told why not), rather than opening the bag's window.
     */
    public static boolean useInHand(net.minecraft.client.player.LocalPlayer player, InteractionHand hand) {
        if (replaying || !ChestConfig.wornBackpacks() || !(player.getItemInHand(hand).getItem() instanceof BackpackItem)) return false;
        // a scene, or one on its way: nothing more opens meanwhile
        if (Scene.active() || asked >= 0 || coming != null) return true;
        if (airborne(player)) {
            Minecraft.getInstance().gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("cinematicchests.backpack.airborne"), false);
            return true;
        }
        asked = 0;
        askedHand = hand;
        send(new BackpackPayloads.PutDown(false, hand.ordinal()));
        return true;
    }

    private static void send(BackpackPayloads.PutDown payload) {
        //? if forge {
        /*com.cinematicchests.forge.CinematicChestsForge.CHANNEL.sendToServer(payload);
        *///?} else {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
        //?}
    }

    /**
     * Off the ground with nothing holding the player up. Swimming, climbing and riding aren't: there the bag can't be set down
     * either, and opens its normal way.
     */
    private static boolean airborne(net.minecraft.client.player.LocalPlayer player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.onClimbable() && !player.isPassenger();
    }

    /**
     * The server's answer: where the bag now stands, or null when it stays on. Then, for want of room the player is told so;
     * otherwise (no building here, a slot that can't be emptied) it opens its normal way.
     */
    public static void setDown(@Nullable BlockPos pos, boolean noRoom) {
        asked = -1;
        InteractionHand hand = askedHand;
        askedHand = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (pos != null) {
            coming = pos;
            comingFor = 0;
            return;
        }
        if (noRoom) {
            minecraft.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("cinematicchests.backpack.no_room"), false);
            return;
        }
        if (hand != null) {
            // the held bag, used over again (now its window opens)
            if (minecraft.player == null || minecraft.gameMode == null) return;
            replaying = true;
            try {
                minecraft.gameMode.useItem(minecraft.player, hand);
            } finally {
                replaying = false;
            }
            return;
        }
        //? if forge {
        /*net.p3pp3rf1y.sophisticatedbackpacks.network.SBPPacketHandler.INSTANCE.sendToServer(new net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackOpenMessage());
        *///?} else {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new net.p3pp3rf1y.sophisticatedbackpacks.network.BackpackOpenPayload());
        //?}
    }
}
//?}
