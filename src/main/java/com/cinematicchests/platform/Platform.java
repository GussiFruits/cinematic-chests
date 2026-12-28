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

    /**
     * The fluid container on the player's cursor (in their open menu) poured into the block's tanks on {@code side}, or, empty,
     * filled from them; whether anything moved.
     */
    default boolean clickTank(net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos,
                              @javax.annotation.Nullable net.minecraft.core.Direction side) {
        return false;
    }
}
