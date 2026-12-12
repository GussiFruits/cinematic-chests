//? if fabric {
/*package com.cinematicchests.fabric;

import com.cinematicchests.ChestConfig;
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
        // Fabric has no "every mod's blocks are in" moment while mods initialise: the stations are registered once the game has
        // started (the client, in CinematicChestsFabricClient) or a dedicated server is starting, whichever comes first
        ServerLifecycleEvents.SERVER_STARTING.register(server -> CinematicChests.setup());
    }
}
*///?}
