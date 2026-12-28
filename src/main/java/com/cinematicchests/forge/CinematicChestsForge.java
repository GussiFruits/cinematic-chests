//? if forge {
/*package com.cinematicchests.forge;

import com.cinematicchests.ChestConfig;
import com.cinematicchests.ContainerSync;
import com.cinematicchests.ContainersPayload;
import com.cinematicchests.CinematicChests;
import com.cinematicchests.BackpackPayloads;
import com.cinematicchests.SetFilterSlotPayload;
import com.cinematicchests.StartupConfig;
import com.cinematicchests.client.ChestsClient;
import com.cinematicchests.client.WornBackpackClient;
import com.cinematicchests.compat.WornBackpacks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.ModList;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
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
        // the backpack key's ask to set the worn backpack down, and the server's answer
        CHANNEL.messageBuilder(BackpackPayloads.PutDown.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BackpackPayloads.PutDown::encode)
                .decoder(BackpackPayloads.PutDown::decode)
                .consumerMainThread(BackpackPayloads.PutDown::handle)
                .add();
        CHANNEL.messageBuilder(BackpackPayloads.SetDown.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BackpackPayloads.SetDown::encode)
                .decoder(BackpackPayloads.SetDown::decode)
                .consumerMainThread(BackpackPayloads.SetDown::handle)
                .add();
        // the server's storage list
        CHANNEL.messageBuilder(ContainersPayload.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ContainersPayload::encode)
                .decoder(ContainersPayload::decode)
                .consumerMainThread((payload, context) -> {
                    net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> payload::apply);
                    context.get().setPacketHandled(true);
                })
                .add();
        // a click on a tank gauge with a fluid container
        CHANNEL.messageBuilder(com.cinematicchests.TankClickPayload.class, 4, NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.cinematicchests.TankClickPayload::encode)
                .decoder(com.cinematicchests.TankClickPayload::decode)
                .consumerMainThread((payload, context) -> {
                    com.cinematicchests.TankClickPayload.handle(payload, context.get().getSender());
                    context.get().setPacketHandled(true);
                })
                .add();
        // the storage list: built from the server's data when it starts and on /reload, sent as players join and after a reload
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.server.ServerStartedEvent event) ->
                ContainerSync.reload(event.getServer().getResourceManager()));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                ContainerSync.reload(event.getPlayerList().getServer().getResourceManager());
                for (ServerPlayer player : event.getPlayerList().getPlayers()) {
                    CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), ContainerSync.payload());
                }
            } else {
                CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(event::getPlayer), ContainerSync.payload());
            }
        });
        if (ModList.get().isLoaded("sophisticatedbackpacks")) {
            Backpacks.init();
        }
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(CinematicChests::setup));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.init(modBus);
        }
    }

    /^* A worn backpack set down while it is worked, picked back up after: kept apart, as it names Sophisticated's classes. ^/
    private static final class Backpacks {
        static void init() {
            MinecraftForge.EVENT_BUS.addListener((TickEvent.PlayerTickEvent event) -> {
                if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) WornBackpacks.tick(player);
            });
            MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
                if (event.getEntity() instanceof ServerPlayer player) WornBackpacks.loggedOut(player);
            });
            MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
                if (event.getEntity() instanceof ServerPlayer player) WornBackpacks.died(player);
            });
            MinecraftForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> WornBackpacks.stopping(event.getServer().getPlayerList().getPlayers()));
        }
    }

    /^* Kept apart so a dedicated server never loads the client classes it names. ^/
    private static final class Client {
        static void init(IEventBus modBus) {
            // leaving a server, its storage list goes with it
            MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) ->
{
                        com.cinematicchests.StorageBlocks.clear();
                        com.cinematicchests.client.Lids.clear();
                    });
            modBus.addListener((RegisterKeyMappingsEvent event) -> ChestsClient.keys().forEach(event::register));
            MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RegisterClientCommandsEvent event) ->
                    event.getDispatcher().register(com.cinematicchests.client.Inspect.command()));
            // lid files, from the resource packs
            modBus.addListener((net.minecraftforge.client.event.RegisterClientReloadListenersEvent event) -> event.registerReloadListener(
                    (net.minecraft.server.packs.resources.ResourceManagerReloadListener) com.cinematicchests.client.Lids::reload));
            MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderLevelStageEvent event) -> {
                if (event.getStage() == net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                    com.cinematicchests.client.Lids.renderStage(event.getPoseStack(), event.getCamera().getPosition());
                }
            });
            if (ModList.get().isLoaded("sophisticatedbackpacks")) {
                // Sophisticated reads its backpack key on every client tick at HIGH priority (both phases): ours goes first
                MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGHEST, false, (TickEvent.ClientTickEvent event) -> {
                    if (event.phase == TickEvent.Phase.START) WornBackpackClient.tick();
                });
            }
        }
    }
}
*///?}
