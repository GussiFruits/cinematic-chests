//? if neoforge {
package com.cinematicchests.neoforge;

import com.cinematicchests.ChestConfig;
import com.cinematicchests.CinematicChests;
import com.cinematicchests.SetFilterSlotPayload;
import com.cinematicchests.StartupConfig;
import com.cinematicchests.client.ChestsClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(CinematicChests.MODID)
public final class CinematicChestsNeoForge {
    public CinematicChestsNeoForge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ChestConfig.SPEC);
        // loaded at once, so the block list is known in common setup, on both sides alike
        container.registerConfig(ModConfig.Type.STARTUP, StartupConfig.SPEC);
        modBus.addListener(FMLCommonSetupEvent.class, event -> CinematicChests.setup());
        // a filter slot set from the scene (it holds a pattern, not an item, so it is not an ordinary slot click)
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .playToServer(SetFilterSlotPayload.TYPE, SetFilterSlotPayload.STREAM_CODEC, SetFilterSlotPayload::handle));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.init(modBus);
        }
    }

    /** Kept apart so a dedicated server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener(FMLClientSetupEvent.class, event -> ChestsClient.registerScenes());
            modBus.addListener(RegisterKeyMappingsEvent.class, event -> ChestsClient.keys().forEach(event::register));
        }
    }
}
//?}
