//? if neoforge {
package com.cinematicchests.neoforge;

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
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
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
        // and the backpack key's ask to set the worn backpack down, with the server's answer
        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1")
                .playToServer(SetFilterSlotPayload.TYPE, SetFilterSlotPayload.STREAM_CODEC, SetFilterSlotPayload::handle)
                // a click on a tank gauge with a fluid container
                .playToServer(com.cinematicchests.TankClickPayload.TYPE, com.cinematicchests.TankClickPayload.STREAM_CODEC,
                        (payload, context) -> com.cinematicchests.TankClickPayload.handle(payload, context.player() instanceof ServerPlayer player ? player : null))
                .playToServer(BackpackPayloads.PutDown.TYPE, BackpackPayloads.PutDown.STREAM_CODEC, BackpackPayloads.PutDown::handle)
                .playToClient(BackpackPayloads.SetDown.TYPE, BackpackPayloads.SetDown.STREAM_CODEC, BackpackPayloads.SetDown::handle)
                // the server's storage list
                .playToClient(ContainersPayload.TYPE, ContainersPayload.STREAM_CODEC, (payload, context) -> payload.apply()));
        // the storage list: built from the server's data when it starts and on /reload, sent as players join and after a reload
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> ContainerSync.reload(event.getServer().getResourceManager()));
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, event -> {
            if (event.getPlayer() == null) ContainerSync.reload(event.getPlayerList().getServer().getResourceManager());
            event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, ContainerSync.payload()));
        });
        if (ModList.get().isLoaded("sophisticatedbackpacks")) {
            Backpacks.init();
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            Client.init(modBus);
        }
    }

    /** A worn backpack set down while it is worked, picked back up after: kept apart, as it names Sophisticated's classes. */
    private static final class Backpacks {
        static void init() {
            NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, event -> {
                if (event.getEntity() instanceof ServerPlayer player) WornBackpacks.tick(player);
            });
            NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
                if (event.getEntity() instanceof ServerPlayer player) WornBackpacks.loggedOut(player);
            });
            NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, event -> {
                if (event.getEntity() instanceof ServerPlayer player) WornBackpacks.died(player);
            });
            NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, event -> WornBackpacks.stopping(event.getServer().getPlayerList().getPlayers()));
        }
    }

    /** Kept apart so a dedicated server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            // leaving a server, its storage list goes with it
            NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut.class,
                    event -> {
                        com.cinematicchests.StorageBlocks.clear();
                        com.cinematicchests.client.Lids.clear();
                    });
            modBus.addListener(RegisterKeyMappingsEvent.class, event -> ChestsClient.keys().forEach(event::register));
            NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RegisterClientCommandsEvent.class,
                    event -> event.getDispatcher().register(com.cinematicchests.client.Inspect.command()));
            // lid files, from the resource packs
            modBus.addListener(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent.class, event -> event.registerReloadListener(
                    (net.minecraft.server.packs.resources.ResourceManagerReloadListener) com.cinematicchests.client.Lids::reload));
            NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderLevelStageEvent.class, event -> {
                if (event.getStage() == net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
                    com.cinematicchests.client.Lids.renderStage(event.getPoseStack(), event.getCamera().getPosition());
                }
            });
            if (ModList.get().isLoaded("sophisticatedbackpacks")) {
                NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class, event -> WornBackpackClient.tick());
            }
        }
    }
}
//?}
