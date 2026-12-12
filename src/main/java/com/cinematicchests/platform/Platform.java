package com.cinematicchests.platform;

/** What the shared code needs from the mod loader (NeoForge, Forge or Fabric): each loader's own implementation. */
public interface Platform {
    Platform INSTANCE =
            //? if fabric {
            /*new com.cinematicchests.fabric.FabricPlatform();
            *///?} else if forge {
            /*new com.cinematicchests.forge.ForgePlatform();
            *///?} else {
            new com.cinematicchests.neoforge.NeoForgePlatform();
            //?}

    /** Whether a mod with this id is installed. */
    boolean isModLoaded(String modId);

    /** Whether this is a development run (not a player's game). */
    boolean isDevelopment();

    /** Whether this is the client (not a dedicated server). */
    boolean isClient();
}
