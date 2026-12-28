package com.cinematicchests;

import com.cinematicchests.mixin.AddonStationsAccessor;
import dev.dyslexic.cinematic.api.AddonStations;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which blocks get a storage scene, and how. Vanilla's chests, ender chest, barrel and shulker boxes are always in; blocks from
 * other mods come in by detection (they extend those vanilla classes), by container files ({@link ContainerRule}: this mod's
 * own for the mods it supports, and any a data pack or another mod adds), or by name in the {@code extraContainers} config.
 * <p>
 * The server builds the list whenever its data is loaded (starting, and on {@code /reload}) and sends it to every player
 * ({@link Synced}); the client registers what it was sent. Cinematic Interactions needs both sides to agree on which blocks
 * are stations, and this way they always do, whatever is installed on each.
 */
public final class StorageBlocks {
    private StorageBlocks() {}

    /**
     * @param vanilla whether the server opens it with this add-on's own copy of vanilla's rules ({@link StorageMenus}); a modded
     *                block is opened by running its own right-click, so its mod's rules, extra data and statistics all apply
     * @param turn    quarter turns clockwise (seen from above) from the side the block's facing names to the side it is worked
     *                from: some mods' models face another way than their facing property (Macaw's furniture)
     * @param itemTurn quarter turns clockwise that bring the front of the block's item model to where a vanilla model has its
     *                front, so that the item shows its front in a scene
     * @param source  where it comes from: vanilla, detected, a container file's id, or config
     * @param slots   which of the block's own slots its scene shows ({@link ContainerRule#slots}); empty for all
     * @param tanks   the sides its fluid tanks are read from ({@link ContainerRule#tanks})
     */
    public record Entry(Block block, Storage shape, boolean vanilla, ResourceLocation sceneId, int turn, int itemTurn, String source,
                        String slots, String tanks) {
        /** The sides the scene can be worked from. */
        public List<Direction> sides(BlockState state) {
            List<Direction> sides = shape.sides(state);
            if (turn == 0) return sides;
            List<Direction> turned = new ArrayList<>(sides.size());
            for (Direction side : sides) {
                Direction d = side;
                for (int i = 0; i < turn; i++) d = d.getClockWise();
                turned.add(d);
            }
            return turned;
        }

        /** The menu class the scene expects. A modded block may open any menu, so it is accepted whatever it is. */
        public Class<? extends AbstractContainerMenu> menuClass() {
            if (!vanilla) return AbstractContainerMenu.class;
            return shape == Storage.SHULKER_BOX ? ShulkerBoxMenu.class : ChestMenu.class;
        }

        Synced synced() {
            return new Synced(BuiltInRegistries.BLOCK.getKey(block), shape, vanilla, turn, itemTurn, source, slots, tanks);
        }
    }

    /** An entry as the server sends it to players. */
    public record Synced(ResourceLocation block, Storage shape, boolean vanilla, int turn, int itemTurn, String source, String slots, String tanks) {}

    /** Replaced whole, never changed in place: read from the render thread while the server thread builds a new one. */
    private static volatile Map<Block, Entry> entries = Map.of();

    @Nullable
    public static Entry get(BlockState state) {
        return entries.get(state.getBlock());
    }

    public static Collection<Entry> entries() {
        return entries.values();
    }

    /** Whether this scene id is one of ours. */
    public static boolean owns(@Nullable ResourceLocation sceneId) {
        return sceneId != null && CinematicChests.MODID.equals(sceneId.getNamespace());
    }

    // ---- building the list (server) ----------------------------------------------------------------------

    private static ResourceLocation sceneId(Block block, boolean vanilla) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, vanilla ? id.getPath() : id.getNamespace() + "/" + id.getPath());
    }

    private static Entry vanilla(Block block, Storage shape) {
        return new Entry(block, shape, true, sceneId(block, true), 0, 0, "vanilla", "", "");
    }

    private static Entry modded(Block block, Storage shape, int turn, int itemTurn, String source, String slots, String tanks) {
        return new Entry(block, shape, false, sceneId(block, false), turn, itemTurn, source, slots, tanks);
    }

    /**
     * Server: builds the list from the container files of the server's data ({@code packRules}) and the config, registers it,
     * and returns it to be sent to the players.
     */
    public static List<Synced> rebuild(List<ContainerRule> packRules) {
        Map<Block, Entry> built = new LinkedHashMap<>();
        built.put(Blocks.CHEST, vanilla(Blocks.CHEST, Storage.CHEST));
        built.put(Blocks.TRAPPED_CHEST, vanilla(Blocks.TRAPPED_CHEST, Storage.CHEST));
        built.put(Blocks.ENDER_CHEST, vanilla(Blocks.ENDER_CHEST, Storage.ENDER_CHEST));
        built.put(Blocks.BARREL, vanilla(Blocks.BARREL, Storage.BARREL));
        // the plain shulker box and its sixteen colours
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof ShulkerBoxBlock && "minecraft".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
                built.put(block, vanilla(block, Storage.SHULKER_BOX));
            }
        }

        List<Pattern> excluded = new ArrayList<>();
        for (String line : StartupConfig.EXCLUDED.get()) {
            Pattern pattern = ContainerRule.idPattern(line);
            if (pattern != null) excluded.add(pattern);
            else CinematicChests.LOGGER.warn("[Cinematic Chests] excluded: '{}' is not a block id", line);
        }

        if (StartupConfig.AUTO_DETECT.get()) {
            for (Block block : BuiltInRegistries.BLOCK) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                if ("minecraft".equals(id.getNamespace()) || built.containsKey(block)) continue;
                Storage shape = block instanceof ShulkerBoxBlock ? Storage.SHULKER_BOX
                        : block instanceof EnderChestBlock ? Storage.ENDER_CHEST
                        : block instanceof ChestBlock ? Storage.CHEST
                        : block instanceof BarrelBlock ? Storage.BARREL
                        : null;
                if (shape != null) built.put(block, modded(block, shape, 0, 0, "detected", "", ContainerRule.AUTO_TANKS));
            }
        }

        // container files (this mod's own only with builtInSupport on), then the config's lines, which win
        List<ContainerRule> rules = new ArrayList<>();
        for (ContainerRule rule : packRules) {
            if (!StartupConfig.BUILT_IN.get() && rule.source().startsWith(CinematicChests.MODID + ":")) continue;
            if (rule.applies()) rules.add(rule);
        }
        for (String line : StartupConfig.EXTRA.get()) {
            ContainerRule rule = ContainerRule.fromLine(line);
            if (rule == null) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] extraContainers: can't read '{}' (expected modid:block=chest|barrel|shulker|front|top|coffin, optionally with _back, _cw or _ccw, and /N)", line);
            } else {
                rules.add(rule);
            }
        }
        for (ContainerRule rule : rules) {
            int matched = 0;
            for (Block block : BuiltInRegistries.BLOCK) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                if (!rule.matches(id)) continue;
                matched++;
                if ("minecraft".equals(id.getNamespace())) {
                    CinematicChests.LOGGER.warn("[Cinematic Chests] {}: '{}' is a vanilla block; only modded blocks can be added", rule.source(), id);
                } else {
                    // a later rule overrides an earlier one, and any rule a detected shape
                    built.put(block, modded(block, rule.shape(), rule.turn(), rule.itemTurn(), rule.source(), rule.slots(), rule.tanks()));
                }
            }
            if (matched == 0) {
                CinematicChests.LOGGER.debug("[Cinematic Chests] {}: no block matches", rule.source());
            }
        }
        built.values().removeIf(entry -> matches(excluded, BuiltInRegistries.BLOCK.getKey(entry.block())));
        register(built);
        CinematicChests.LOGGER.info("[Cinematic Chests] modded storage: {}", describe());
        return entries.values().stream().map(Entry::synced).toList();
    }

    // ---- what the server sent (client) ---------------------------------------------------------------------

    /** Client: registers the list the server sent. Blocks this client doesn't have are left out. */
    public static void accept(List<Synced> synced) {
        Map<Block, Entry> built = new LinkedHashMap<>();
        for (Synced s : synced) {
            Block block = BuiltInRegistries.BLOCK.getOptional(s.block()).orElse(null);
            if (block == null) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] the server has storage scenes for {}, which this client doesn't have", s.block());
                continue;
            }
            built.put(block, new Entry(block, s.shape(), s.vanilla(), sceneId(block, s.vanilla()), s.turn(), s.itemTurn(), s.source(), s.slots(), s.tanks()));
        }
        register(built);
    }

    /** Client: leaving a server, its list goes with it. */
    public static void clear() {
        register(Map.of());
    }

    private static List<String> describe() {
        return entries.values().stream().filter(e -> !e.vanilla())
                .map(e -> BuiltInRegistries.BLOCK.getKey(e.block()) + "=" + e.shape().name().toLowerCase(java.util.Locale.ROOT)
                        + (e.turn() == 0 ? "" : e.turn() == 2 ? "_back" : e.turn() == 1 ? "_cw" : "_ccw")
                        + (e.itemTurn() == e.turn() ? "" : "/" + e.itemTurn())).toList();
    }

    private static boolean matches(List<Pattern> patterns, ResourceLocation id) {
        String text = id.toString();
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).matches()) return true;
        }
        return false;
    }

    /**
     * Replaces this mod's stations in Cinematic Interactions with these. The public {@link AddonStations#register} refuses
     * vanilla blocks, so the definitions go straight into its tables, under the same lock its own methods take. Other add-ons
     * keep the normal checks, and a block another add-on already gave a scene is left to it.
     */
    private static void register(Map<Block, Entry> built) {
        int added = 0;
        synchronized (AddonStations.class) {
            Map<ResourceLocation, AddonStations.Definition> byId = AddonStationsAccessor.cinematicchests$byId();
            Map<ResourceLocation, AddonStations.Definition> byBlock = AddonStationsAccessor.cinematicchests$byBlock();
            byId.keySet().removeIf(StorageBlocks::owns);
            byBlock.values().removeIf(definition -> owns(definition.id()));
            for (var it = built.values().iterator(); it.hasNext(); ) {
                Entry entry = it.next();
                ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(entry.block());
                if (byBlock.containsKey(blockId) || byId.containsKey(entry.sceneId())) {
                    CinematicChests.LOGGER.warn("[Cinematic Chests] {} already has a cinematic scene; leaving it alone", blockId);
                    it.remove();
                    continue;
                }
                AddonStations.Definition definition = new AddonStations.Definition(entry.sceneId(), blockId, entry.menuClass(), entry::sides);
                byId.put(entry.sceneId(), definition);
                byBlock.put(blockId, definition);
                added++;
            }
            entries = Map.copyOf(built);
        }
        CinematicChests.LOGGER.debug("[Cinematic Chests] registered {} storage stations", added);
    }

    /** For the startup config's comments. */
    static final List<String> EXAMPLE_EXTRA = List.of("sophisticatedstorage:*chest=chest", "sophisticatedstorage:*barrel=barrel", "somemod:crate=front");
}
