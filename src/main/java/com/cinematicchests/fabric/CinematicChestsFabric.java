//? if fabric {
/*package com.cinematicchests.fabric;

import com.cinematicchests.ChestConfig;
import com.cinematicchests.ContainerSync;
import com.cinematicchests.ContainersPayload;
import com.cinematicchests.CinematicChests;
import com.cinematicchests.StartupConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.neoforged.fml.config.ModConfig;

public final class CinematicChestsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // the same config files as on NeoForge, through Forge Config API Port
        //? if >=1.21.11 {
        /^var registry = fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry.INSTANCE;
        ^///?} else {
        var registry = fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry.INSTANCE;
        //?}
        registry.register(CinematicChests.MODID, ModConfig.Type.CLIENT, ChestConfig.SPEC);
        registry.register(CinematicChests.MODID, ModConfig.Type.STARTUP, StartupConfig.SPEC);
        // Fabric has no "every mod's blocks are in" moment while mods initialise: the startup checks run once the game has
        // started (the client, in CinematicChestsFabricClient) or a dedicated server is starting, whichever comes first
        ServerLifecycleEvents.SERVER_STARTING.register(server -> CinematicChests.setup());
        // the storage list: built from the server's data when it starts and on /reload, sent as players join and after a reload
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(ContainersPayload.TYPE, ContainersPayload.STREAM_CODEC);
        // a click on a tank gauge with a fluid container (handled on the server thread)
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(com.cinematicchests.TankClickPayload.TYPE, com.cinematicchests.TankClickPayload.STREAM_CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(com.cinematicchests.TankClickPayload.TYPE,
                (payload, context) -> com.cinematicchests.TankClickPayload.handle(payload, context.player()));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ContainerSync.reload(server.getResourceManager()));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) ContainerSync.reload(resources);
        });
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, ContainerSync.payload()));
    }
}
*///?}
