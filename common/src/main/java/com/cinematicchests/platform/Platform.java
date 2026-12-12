package com.cinematicchests.platform;

import java.util.ServiceLoader;

/** What the shared code needs from the mod loader (NeoForge or Fabric). Each loader's module provides one, found as a service. */
public interface Platform {
    Platform INSTANCE = load(Platform.class);

    /** Whether a mod with this id is installed. */
    boolean isModLoaded(String modId);

    /** Whether this is a development run (not a player's game). */
    boolean isDevelopment();

    /** Whether this is the client (not a dedicated server). */
    boolean isClient();

    static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, type.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("[Cinematic Chests] no " + type.getSimpleName() + " for this mod loader"));
    }
}
