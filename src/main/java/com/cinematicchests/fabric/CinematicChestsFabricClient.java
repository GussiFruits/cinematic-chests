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
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            CinematicChests.setup();
            ChestsClient.registerScenes();
        });
    }
}
*///?}
