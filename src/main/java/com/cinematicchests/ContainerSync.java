package com.cinematicchests;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Server side of the storage list: read from the server's data (every {@code cinematicchests/containers} file of its data
 * packs and mods, {@link ContainerRule}) when it starts and on {@code /reload}, then sent to the players. Each loader calls
 * {@link #reload} and sends {@link #payload} at the right moments.
 */
public final class ContainerSync {
    private ContainerSync() {}

    /** Where container files live in a data pack: {@code data/<namespace>/cinematicchests/containers/<name>.json}. */
    public static final String FOLDER = CinematicChests.MODID + "/containers";

    private static volatile ContainersPayload payload = new ContainersPayload(List.of());

    /** Reads the container files and rebuilds the list: the server is starting, or its data was reloaded. */
    public static void reload(ResourceManager resources) {
        payload = new ContainersPayload(StorageBlocks.rebuild(load(resources)));
    }

    /** What to send to a player. */
    public static ContainersPayload payload() {
        return payload;
    }

    /** Every container file, in the order of their ids (a later rule overrides an earlier one for the same block). */
    static List<ContainerRule> load(ResourceManager resources) {
        Map<ResourceLocation, Resource> files = new TreeMap<>(resources.listResources(FOLDER, id -> id.getPath().endsWith(".json")));
        List<ContainerRule> rules = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Resource> file : files.entrySet()) {
            ResourceLocation path = file.getKey();
            // somemod:cinematicchests/containers/crates.json -> somemod:crates
            String name = path.getPath().substring(FOLDER.length() + 1, path.getPath().length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(path.getNamespace(), name);
            try (Reader reader = file.getValue().openAsReader()) {
                JsonElement json = JsonParser.parseReader(reader);
                rules.addAll(ContainerRule.fromFile(id, json));
            } catch (Exception e) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] could not read container file {}: {}", path, e.getMessage());
            }
        }
        return rules;
    }
}
