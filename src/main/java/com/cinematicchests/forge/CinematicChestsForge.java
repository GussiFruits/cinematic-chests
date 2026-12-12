//? if forge {
/*package com.cinematicchests.forge;

import com.cinematicchests.ChestConfig;
import com.cinematicchests.CinematicChests;
import com.cinematicchests.SetFilterSlotPayload;
import com.cinematicchests.StartupConfig;
import com.cinematicchests.client.ChestsClient;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(CinematicChests.MODID)
public final class CinematicChestsForge {
    private static final String PROTOCOL = "1";
    /^* The scene's own messages to the server: a filter slot set from the scene. ^/
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(CinematicChests.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public CinematicChestsForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ChestConfig.SPEC);
        // loaded before common setup, so the block list is known there, on both sides alike
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, StartupConfig.SPEC, CinematicChests.MODID + "-startup.toml");
        // a filter slot set from the scene (it holds a pattern, not an item, so it is not an ordinary slot click)
        CHANNEL.messageBuilder(SetFilterSlotPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetFilterSlotPayload::encode)
                .decoder(SetFilterSlotPayload::decode)
                .consumerMainThread(SetFilterSlotPayload::handle)
                .add();
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(CinematicChests::setup));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.init(modBus);
        }
    }

    /^* Kept apart so a dedicated server never loads the client classes it names. ^/
    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ChestsClient::registerScenes));
            modBus.addListener((RegisterKeyMappingsEvent event) -> ChestsClient.keys().forEach(event::register));
        }
    }
}
*///?}
