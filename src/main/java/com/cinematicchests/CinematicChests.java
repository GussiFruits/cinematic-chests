package com.cinematicchests;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.slf4j.Logger;

@Mod(CinematicChests.MODID)
public final class CinematicChests {
    public static final String MODID = "cinematicchests";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final String PROTOCOL = "1";
    /** The scene's own messages to the server: a filter slot set from the scene. */
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public CinematicChests() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ChestConfig.SPEC);
        // loaded before common setup, so the block list is known there, on both sides alike
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, StartupConfig.SPEC, MODID + "-startup.toml");
        // a filter slot set from the scene (it holds a pattern, not an item, so it is not an ordinary slot click)
        CHANNEL.messageBuilder(SetFilterSlotPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SetFilterSlotPayload::encode)
                .decoder(SetFilterSlotPayload::decode)
                .consumerMainThread(SetFilterSlotPayload::handle)
                .add();
        // Both sides must know the stations: the server starts the session, the client plays the scene.
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            StorageBlocks.registerStations();
            if (!FMLEnvironment.production) {
                // dev only: load the patched host classes now, so a mixin that no longer fits fails at startup, not in play
                loadForMixinCheck("dev.dyslexic.cinematic.station.MenuActions");
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    loadForMixinCheck("dev.dyslexic.cinematic.client.Scene");
                    loadForMixinCheck("dev.dyslexic.cinematic.api.client.AddonScenes");
                    loadForMixinCheck("dev.dyslexic.cinematic.client.SceneScreen");
                    loadForMixinCheck("dev.dyslexic.cinematic.client.Reach");
                    // fully linked, not just loaded: proves the scene runs without any optional mod (-Pbare) installed
                    try {
                        Class.forName("com.cinematicchests.client.StorageScene", true, CinematicChests.class.getClassLoader());
                        LOGGER.info("[Cinematic Chests] scene class linked fine (Sophisticated Core present: {})",
                                ModList.get().isLoaded("sophisticatedcore"));
                    } catch (Throwable t) {
                        throw new IllegalStateException("[Cinematic Chests] the scene class needs a mod that is not installed", t);
                    }
                }
            }
        }));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.cinematicchests.client.ChestsClient.init(modBus);
        }
    }

    private static void loadForMixinCheck(String name) {
        try {
            // loading (not initialising) is enough: mixins are applied when the class is defined
            Class.forName(name, false, CinematicChests.class.getClassLoader());
            LOGGER.info("[Cinematic Chests] mixin target loaded: {}", name);
        } catch (Throwable t) {
            throw new IllegalStateException("[Cinematic Chests] mixin target failed to load: " + name, t);
        }
    }
}
