//? if fabric {
/*package com.cinematicchests.fabric;

import com.cinematicchests.CinematicChests;
import com.cinematicchests.client.ChestsClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

public final class CinematicChestsFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ChestsClient.keys().forEach(KeyBindingHelper::registerKeyBinding);
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> CinematicChests.setup());
        // the server's storage list; leaving the server, it goes with it
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(com.cinematicchests.ContainersPayload.TYPE,
                (payload, context) -> payload.apply());
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(com.cinematicchests.client.Inspect.command()));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                com.cinematicchests.StorageBlocks.clear());
    }
}
*///?}
