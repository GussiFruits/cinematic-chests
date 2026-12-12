//? if fabric {
/*package com.cinematicchests.fabric;

import com.cinematicchests.ChestConfig;
import com.cinematicchests.CinematicChests;
import com.cinematicchests.StartupConfig;
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.neoforged.fml.config.ModConfig;

public final class CinematicChestsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // the same config files as on NeoForge, through Forge Config API Port
        NeoForgeConfigRegistry.INSTANCE.register(CinematicChests.MODID, ModConfig.Type.CLIENT, ChestConfig.SPEC);
        NeoForgeConfigRegistry.INSTANCE.register(CinematicChests.MODID, ModConfig.Type.STARTUP, StartupConfig.SPEC);
        // Fabric has no "every mod's blocks are in" moment while mods initialise: the stations are registered once the game has
        // started (the client, in CinematicChestsFabricClient) or a dedicated server is starting, whichever comes first
        ServerLifecycleEvents.SERVER_STARTING.register(server -> CinematicChests.setup());
    }
}
*///?}
