package com.cinematicchests;

import com.cinematicchests.platform.Platform;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

/** Shared by both loaders: the mod's id, its log, and the setup each loader runs once every mod's blocks are registered. */
public final class CinematicChests {
    public static final String MODID = "cinematicchests";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static boolean setUp;

    private CinematicChests() {}

    /**
     * Registers the storage stations; on both sides alike, as the server starts the session and the client plays the scene.
     * Runs once: a loader may reach it from more than one place.
     */
    public static synchronized void setup() {
        if (setUp) {
            return;
        }
        setUp = true;
        StorageBlocks.registerStations();
        if (Platform.INSTANCE.isDevelopment()) {
            // dev only: load the patched host classes now, so a mixin that no longer fits fails at startup, not in play
            loadForMixinCheck("dev.dyslexic.cinematic.station.MenuActions");
            if (Platform.INSTANCE.isClient()) {
                loadForMixinCheck("dev.dyslexic.cinematic.client.Scene");
                loadForMixinCheck("dev.dyslexic.cinematic.api.client.AddonScenes");
                loadForMixinCheck("dev.dyslexic.cinematic.client.SceneScreen");
                // fully linked, not just loaded: proves the scene runs without any optional mod (-Pbare) installed
                try {
                    Class.forName("com.cinematicchests.client.StorageScene", true, CinematicChests.class.getClassLoader());
                    LOGGER.info("[Cinematic Chests] scene class linked fine (Sophisticated Core present: {})",
                            Platform.INSTANCE.isModLoaded("sophisticatedcore"));
                } catch (Throwable t) {
                    throw new IllegalStateException("[Cinematic Chests] the scene class needs a mod that is not installed", t);
                }
            }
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
