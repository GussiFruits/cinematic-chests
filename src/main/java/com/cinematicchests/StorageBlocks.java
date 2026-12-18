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
 * other mods come in by detection (they extend those vanilla classes) or by name in the startup config.
 * <p>
 * Built once in common setup, identically on server and client (the same mods and the same startup config give the same list):
 * Cinematic Interactions needs both sides to agree on which blocks are stations.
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
     */
    public record Entry(Block block, Storage shape, boolean vanilla, ResourceLocation sceneId, int turn, int itemTurn) {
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
    }

    private static final Map<Block, Entry> ENTRIES = new LinkedHashMap<>();

    @Nullable
    public static Entry get(BlockState state) {
        return ENTRIES.get(state.getBlock());
    }

    public static Collection<Entry> entries() {
        return ENTRIES.values();
    }

    /** Whether this scene id is one of ours. */
    public static boolean owns(@Nullable ResourceLocation sceneId) {
        return sceneId != null && CinematicChests.MODID.equals(sceneId.getNamespace());
    }

    // ---- building the list ---------------------------------------------------------------------------

    private static void vanilla(Block block, Storage shape) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        ENTRIES.put(block, new Entry(block, shape, true, ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, id.getPath()), 0, 0));
    }

    private static void modded(Block block, Storage shape, int turn, int itemTurn) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        ENTRIES.put(block, new Entry(block, shape, false,
                ResourceLocation.fromNamespaceAndPath(CinematicChests.MODID, id.getNamespace() + "/" + id.getPath()), turn, itemTurn));
    }

    private static void build() {
        ENTRIES.clear();
        vanilla(Blocks.CHEST, Storage.CHEST);
        vanilla(Blocks.TRAPPED_CHEST, Storage.CHEST);
        vanilla(Blocks.ENDER_CHEST, Storage.ENDER_CHEST);
        vanilla(Blocks.BARREL, Storage.BARREL);
        // the plain shulker box and its sixteen colours
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof ShulkerBoxBlock && "minecraft".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
                vanilla(block, Storage.SHULKER_BOX);
            }
        }

        List<Pattern> excluded = new ArrayList<>();
        for (String line : StartupConfig.EXCLUDED.get()) {
            Pattern pattern = idPattern(line);
            if (pattern != null) excluded.add(pattern);
            else CinematicChests.LOGGER.warn("[Cinematic Chests] excluded: '{}' is not a block id", line);
        }

        if (StartupConfig.AUTO_DETECT.get()) {
            int found = 0;
            for (Block block : BuiltInRegistries.BLOCK) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                if ("minecraft".equals(id.getNamespace()) || matches(excluded, id) || ENTRIES.containsKey(block)) continue;
                Storage shape = block instanceof ShulkerBoxBlock ? Storage.SHULKER_BOX
                        : block instanceof EnderChestBlock ? Storage.ENDER_CHEST
                        : block instanceof ChestBlock ? Storage.CHEST
                        : block instanceof BarrelBlock ? Storage.BARREL
                        : null;
                if (shape != null) {
                    modded(block, shape, 0, 0);
                    found++;
                }
            }
            if (found > 0) {
                CinematicChests.LOGGER.info("[Cinematic Chests] detected {} modded storage blocks: {}", found, describe());
            }
        }

        int listed = 0;
        // the built-in entries for mods known to work (only when the mod is installed), then the player's own, which win
        List<String> lines = new ArrayList<>();
        if (StartupConfig.BUILT_IN.get()) {
            for (Map.Entry<String, List<String>> mod : BUILT_IN.entrySet()) {
                if (com.cinematicchests.platform.Platform.INSTANCE.isModLoaded(mod.getKey())) lines.addAll(mod.getValue());
            }
        }
        lines.addAll(StartupConfig.EXTRA.get());
        for (String line : lines) {
            int eq = line.indexOf('=');
            Pattern pattern = idPattern(eq < 0 ? line : line.substring(0, eq));
            String shapeText = eq < 0 ? "front" : line.substring(eq + 1).trim().toLowerCase(java.util.Locale.ROOT);
            // "/N" after the shape: the item model's quarter turns, when they differ from the block's
            int itemTurn = -1;
            int slash = shapeText.indexOf('/');
            if (slash >= 0) {
                try {
                    itemTurn = Math.floorMod(Integer.parseInt(shapeText.substring(slash + 1).trim()), 4);
                } catch (NumberFormatException e) {
                    shapeText = "";
                }
                if (!shapeText.isEmpty()) shapeText = shapeText.substring(0, slash);
            }
            // "front_back", "front_cw", "front_ccw": a front on another side than the block's facing names
            int turn = 0;
            if (shapeText.endsWith("_back")) turn = 2;
            else if (shapeText.endsWith("_ccw")) turn = 3;
            else if (shapeText.endsWith("_cw")) turn = 1;
            if (turn != 0) shapeText = shapeText.substring(0, shapeText.lastIndexOf('_'));
            if (itemTurn < 0) itemTurn = turn;
            Storage shape = Storage.parse(shapeText);
            if (pattern == null || shape == null) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] extraContainers: can't read '{}' (expected modid:block=chest|barrel|shulker|front|top|coffin, optionally with _back, _cw or _ccw, and /N)", line);
                continue;
            }
            int matched = 0;
            for (Block block : BuiltInRegistries.BLOCK) {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
                if (!pattern.matcher(id.toString()).matches()) continue;
                matched++;
                if ("minecraft".equals(id.getNamespace())) {
                    CinematicChests.LOGGER.warn("[Cinematic Chests] extraContainers: '{}' is a vanilla block; only modded blocks can be added", id);
                } else if (!matches(excluded, id)) {
                    // a listed shape overrides a detected one
                    modded(block, shape, turn, itemTurn);
                    listed++;
                }
            }
            if (matched == 0) {
                // a line for a mod that isn't installed is normal (one config for several modpacks): only say so when debugging
                String namespace = line.contains(":") ? line.substring(0, line.indexOf(':')).trim() : "";
                if (com.cinematicchests.platform.Platform.INSTANCE.isModLoaded(namespace)) {
                    CinematicChests.LOGGER.warn("[Cinematic Chests] extraContainers: no block matches '{}'", line);
                } else {
                    CinematicChests.LOGGER.debug("[Cinematic Chests] extraContainers: '{}' skipped, {} is not installed", line, namespace);
                }
            }
        }
        if (listed > 0) {
            CinematicChests.LOGGER.info("[Cinematic Chests] {} blocks from built-in support and extraContainers; all modded storage: {}", listed, describe());
        }
        ENTRIES.values().removeIf(entry -> entry.vanilla() && matches(excluded, BuiltInRegistries.BLOCK.getKey(entry.block())));
    }

    private static List<String> describe() {
        return ENTRIES.values().stream().filter(e -> !e.vanilla())
                .map(e -> BuiltInRegistries.BLOCK.getKey(e.block()) + "=" + e.shape().name().toLowerCase(java.util.Locale.ROOT)
                        + (e.turn() == 0 ? "" : e.turn() == 2 ? "_back" : e.turn() == 1 ? "_cw" : "_ccw")
                        + (e.itemTurn() == e.turn() ? "" : "/" + e.itemTurn())).toList();
    }

    /**
     * A block id from the config, where {@code *} stands for any run of characters ({@code sophisticatedstorage:*barrel},
     * {@code somemod:*}); null when it can't be a block id.
     */
    @Nullable
    static Pattern idPattern(String text) {
        String trimmed = text.trim().toLowerCase(java.util.Locale.ROOT);
        if (trimmed.isEmpty() || !trimmed.matches("[a-z0-9_.\\-]+:[a-z0-9_./\\-*]+")) {
            return null;
        }
        StringBuilder regex = new StringBuilder();
        for (String part : trimmed.split("\\*", -1)) {
            if (!regex.isEmpty()) regex.append(".*");
            regex.append(Pattern.quote(part));
        }
        return Pattern.compile(regex.toString());
    }

    private static boolean matches(List<Pattern> patterns, ResourceLocation id) {
        String text = id.toString();
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).matches()) return true;
        }
        return false;
    }

    /**
     * Registers every entry as a Cinematic Interactions add-on station. The public {@link AddonStations#register} refuses vanilla
     * blocks, so the definitions go straight into its tables, under the same lock its own methods take. Other add-ons keep
     * the normal checks, and a block another add-on already gave a scene is left to it.
     */
    public static void registerStations() {
        build();
        int added = 0;
        synchronized (AddonStations.class) {
            Map<ResourceLocation, AddonStations.Definition> byId = AddonStationsAccessor.cinematicchests$byId();
            Map<ResourceLocation, AddonStations.Definition> byBlock = AddonStationsAccessor.cinematicchests$byBlock();
            for (var it = ENTRIES.values().iterator(); it.hasNext(); ) {
                Entry entry = it.next();
                ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(entry.block());
                if (byBlock.containsKey(blockId) || byId.containsKey(entry.sceneId())) {
                    CinematicChests.LOGGER.warn("[Cinematic Chests] {} already has a cinematic scene; leaving it alone", blockId);
                    it.remove();
                    continue;
                }
                Storage shape = entry.shape();
                AddonStations.Definition definition = new AddonStations.Definition(entry.sceneId(), blockId, entry.menuClass(), entry::sides);
                byId.put(entry.sceneId(), definition);
                byBlock.put(blockId, definition);
                added++;
            }
        }
        CinematicChests.LOGGER.info("[Cinematic Chests] registered {} storage stations", added);
    }

    /**
     * Mods whose storage is known to work, added whenever the mod is installed (turned off with builtInSupport): mod id to
     * config lines, in the same form as extraContainers.
     */
    static final Map<String, List<String>> BUILT_IN = Map.of(
            "sophisticatedstorage", List.of("sophisticatedstorage:*chest=chest", "sophisticatedstorage:*barrel=barrel",
                    "sophisticatedstorage:*shulker_box=shulker"),
            // Sophisticated Backpacks' placed backpacks (not its sleeping bag): worked from the front, the items lie on top of the bag
            "sophisticatedbackpacks", List.of("sophisticatedbackpacks:*backpack=top"),
            // Mebahel's Draugr chest: a chest by class, but its base is low and its lid only half opens, hanging over where a
            // chest's items lie, so they stand at its front instead
            "mebahelcreaturesdraugr", List.of("mebahelcreaturesdraugr:draugr_chest=front"),
            // Farmer's Delight's cabinets: a door on the front, items standing on it
            "farmersdelight", List.of("farmersdelight:*_cabinet=front"),
            // Graveyard's coffins and its stone sarcophagus: two blocks long, the lid slides off, items lie inside
            "graveyard", List.of("graveyard:*_coffin=coffin", "graveyard:sarcophagus=coffin"),
            // Macaw's Furniture: drawers, wardrobes, bookshelves, cupboards, counters and kitchen cabinets, all opened from the front
            // (its desks carry the same storage but never open it)
            // their facing property names the back of counters and cabinets, and the left side of the rest
            "mcwfurnitures", List.of("mcwfurnitures:*drawer=front_cw/2", "mcwfurnitures:*wardrobe=front_cw/2", "mcwfurnitures:*cupboard=front_cw/2",
                    "mcwfurnitures:*bookshelf=front_cw/2",
                    "mcwfurnitures:*counter=front_back/1", "mcwfurnitures:*kitchen_cabinet=front_back/2"));

    /** For the startup config's comments. */
    static final List<String> EXAMPLE_EXTRA = List.of("sophisticatedstorage:*chest=chest", "sophisticatedstorage:*barrel=barrel", "somemod:crate=front");
}
