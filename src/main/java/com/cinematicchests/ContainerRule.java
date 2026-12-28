package com.cinematicchests;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/**
 * Which blocks get a storage scene, and of what shape: one family of blocks, from a container file of a data pack (or a
 * mod's jar) or a line of the {@code extraContainers} config.
 * <p>
 * A container file, {@code data/<namespace>/cinematicchests/containers/<name>.json}, holds one rule or a list of them:
 * <pre>{@code
 * {
 *   "requires": "somemod",              // optional: a mod id (or a list of them) that must be installed
 *   "blocks": ["somemod:*_crate"],      // block ids; * matches any run of characters
 *   "except": ["somemod:*_bed"],        // optional: block ids it leaves out, of those "blocks" names
 *   "shape": "front",                   // chest, ender_chest, barrel, shulker, front, top or coffin
 *   "front": "facing",                  // optional: facing (default), back, cw or ccw
 *   "item_turn": 0,                     // optional: the item model's quarter turns clockwise (default: as front)
 *   "slots": "0-26"                     // optional: which of the block's own slots its scene shows (default: all):
 *                                       // numbers and ranges, or slot types ("*StorageSlot"), or a list of them
 *   "tanks": ["left", "right"]          // optional: sides to read fluid tanks from, as seen standing at the front (front,
 *                                       // back, left, right, top, bottom); their gauges stand beside the slots. Default: the
 *                                       // block as a whole, unless it has an upgrade rack; [] for none
 * }
 * // or { "containers": [ { ... }, { ... } ] }
 * }</pre>
 *
 * @param source   where the rule comes from, for the log and the inspect command: a file's id, or "config"
 * @param requires mod ids that must all be installed for the rule to apply
 * @param turn     quarter turns clockwise (seen from above) from the side the block's facing names to its front
 * @param itemTurn quarter turns clockwise that bring the front of the block's item model to where a vanilla model has its front
 * @param slots    which of the block's own slots the scene shows, as {@link #slotsText} gives them; empty for all. The block's
 *                 own slots are its menu's slots that aren't the player's, counted from 0 in the menu's order, or named by
 *                 their Java class (its simple or full name, * for any run of characters), which suits a block whose storage
 *                 changes size: the others (a backpack's upgrade or tool slots) are left to its normal window
 * @param tanks    the sides fluid tanks are read from, comma-separated ("left,right"); {@link #AUTO_TANKS} for the block as a
 *                 whole, empty for none
 */
public record ContainerRule(String source, List<String> requires, List<Pattern> blocks, List<Pattern> except, Storage shape,
                            int turn, int itemTurn, String slots, String tanks) {

    /** Tanks read from the block as a whole (no side), unless its scene has an upgrade rack (whose tanks show there). */
    public static final String AUTO_TANKS = "auto";

    /** The rules of one container file; a rule it can't read is left out, and said so. */
    public static List<ContainerRule> fromFile(ResourceLocation file, JsonElement json) {
        List<ContainerRule> rules = new ArrayList<>();
        String source = file.toString();
        if (json.isJsonObject() && json.getAsJsonObject().has("containers")) {
            JsonElement list = json.getAsJsonObject().get("containers");
            if (!list.isJsonArray()) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] {}: \"containers\" must be a list", source);
                return rules;
            }
            int i = 0;
            for (JsonElement element : list.getAsJsonArray()) {
                ContainerRule rule = fromJson(source + "#" + i++, element);
                if (rule != null) rules.add(rule);
            }
        } else {
            ContainerRule rule = fromJson(source, json);
            if (rule != null) rules.add(rule);
        }
        return rules;
    }

    @Nullable
    private static ContainerRule fromJson(String source, JsonElement element) {
        if (!element.isJsonObject()) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] {}: a container must be an object", source);
            return null;
        }
        JsonObject json = element.getAsJsonObject();
        List<String> requires = strings(json.get("requires"));
        List<Pattern> blocks, except;
        String slots, tanks;
        try {
            blocks = patterns(json.get("blocks"));
            except = patterns(json.get("except"));
            slots = slotsText(json.get("slots"));
            tanks = tanksText(json.get("tanks"));
        } catch (IllegalArgumentException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] {}: {}", source, e.getMessage());
            return null;
        }
        if (blocks.isEmpty()) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] {}: no \"blocks\"", source);
            return null;
        }
        Storage shape = json.has("shape") ? Storage.parse(json.get("shape").getAsString()) : null;
        if (shape == null) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] {}: \"shape\" must be one of chest, ender_chest, barrel, shulker, front, top, coffin", source);
            return null;
        }
        Integer turn = json.has("front") ? turn(json.get("front").getAsString()) : Integer.valueOf(0);
        if (turn == null) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] {}: \"front\" must be facing, back, cw or ccw", source);
            return null;
        }
        int itemTurn = json.has("item_turn") ? Math.floorMod(json.get("item_turn").getAsInt(), 4) : turn;
        return new ContainerRule(source, requires, blocks, except, shape, turn, itemTurn, slots, tanks);
    }

    /**
     * A line of the {@code extraContainers} config: {@code modid:block=shape}, the shape optionally followed by {@code _back},
     * {@code _cw} or {@code _ccw} (the front) and {@code /N} (the item's quarter turns); null when it can't be read.
     */
    @Nullable
    public static ContainerRule fromLine(String line) {
        int eq = line.indexOf('=');
        Pattern pattern = idPattern(eq < 0 ? line : line.substring(0, eq));
        String shapeText = eq < 0 ? "front" : line.substring(eq + 1).trim().toLowerCase(Locale.ROOT);
        int itemTurn = -1;
        int slash = shapeText.indexOf('/');
        if (slash >= 0) {
            try {
                itemTurn = Math.floorMod(Integer.parseInt(shapeText.substring(slash + 1).trim()), 4);
            } catch (NumberFormatException e) {
                return null;
            }
            shapeText = shapeText.substring(0, slash);
        }
        int turn = 0;
        for (String suffix : List.of("_back", "_ccw", "_cw")) {
            if (shapeText.endsWith(suffix)) {
                turn = turn(suffix.substring(1));
                shapeText = shapeText.substring(0, shapeText.length() - suffix.length());
                break;
            }
        }
        Storage shape = Storage.parse(shapeText);
        if (pattern == null || shape == null) return null;
        return new ContainerRule("config", List.of(), List.of(pattern), List.of(), shape, turn, itemTurn < 0 ? turn : itemTurn, "", AUTO_TANKS);
    }

    /** Whether the rule applies here: every mod it needs is installed. */
    public boolean applies() {
        for (String mod : requires) {
            if (!com.cinematicchests.platform.Platform.INSTANCE.isModLoaded(mod)) return false;
        }
        return true;
    }

    public boolean matches(ResourceLocation id) {
        return matches(blocks, except, id);
    }

    /** Whether {@code id} is one of {@code blocks} and none of {@code except}. */
    static boolean matches(List<Pattern> blocks, List<Pattern> except, ResourceLocation id) {
        String text = id.toString();
        return anyMatch(blocks, text) && !anyMatch(except, text);
    }

    private static boolean anyMatch(List<Pattern> patterns, String text) {
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).matches()) return true;
        }
        return false;
    }

    /** Block id patterns from a string or a list of them (none for null). */
    static List<Pattern> patterns(@Nullable JsonElement element) {
        List<Pattern> patterns = new ArrayList<>();
        for (String id : strings(element)) {
            Pattern pattern = idPattern(id);
            if (pattern == null) throw new IllegalArgumentException("'" + id + "' is not a block id");
            patterns.add(pattern);
        }
        return List.copyOf(patterns);
    }

    /**
     * {@code "slots"}: slot numbers and ranges ({@code "0-26"}) and slot types ({@code "*StorageSlot"}), comma-separated or as a
     * list, as one text ({@code "0-26,*StorageSlot"}); empty for none given (all of them).
     */
    static String slotsText(@Nullable JsonElement element) {
        List<String> parts = new ArrayList<>();
        for (String item : strings(element)) {
            for (String part : item.split(",")) {
                if (!part.isBlank()) parts.add(part.trim());
            }
        }
        if (element != null && !element.isJsonNull() && parts.isEmpty()) throw new IllegalArgumentException("\"slots\" names no slots");
        String text = String.join(",", parts);
        SlotFilter.of(text);
        return text;
    }

    /** {@code "tanks"}: a side or a list of them, as one text ("left,right"); {@link #AUTO_TANKS} when absent. */
    static String tanksText(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) return AUTO_TANKS;
        List<String> sides = new ArrayList<>();
        for (String side : strings(element)) {
            String s = side.trim().toLowerCase(Locale.ROOT);
            if (!List.of("front", "back", "left", "right", "top", "bottom").contains(s)) {
                throw new IllegalArgumentException("\"tanks\": '" + side + "' is not a side (front, back, left, right, top or bottom)");
            }
            if (!sides.contains(s)) sides.add(s);
        }
        return String.join(",", sides);
    }

    /** The slots a {@link #slotsText} names: by number among the block's own, or by type. */
    public record SlotFilter(java.util.BitSet numbers, List<Pattern> types) {
        /** Null for all of them (an empty text). */
        @Nullable
        public static SlotFilter of(String text) {
            if (text.isEmpty()) return null;
            java.util.BitSet numbers = new java.util.BitSet();
            List<Pattern> types = new ArrayList<>();
            for (String part : text.split(",")) {
                String p = part.trim();
                if (p.matches("[0-9]+(\\s*-\\s*[0-9]+)?")) {
                    int dash = p.indexOf('-');
                    int from = Integer.parseInt((dash < 0 ? p : p.substring(0, dash)).trim());
                    int to = dash < 0 ? from : Integer.parseInt(p.substring(dash + 1).trim());
                    if (to < from || to > 4095) throw new IllegalArgumentException("\"slots\": '" + p + "' is not a slot range (as 0-26)");
                    numbers.set(from, to + 1);
                } else if (p.matches("[A-Za-z0-9_$.*]+")) {
                    StringBuilder regex = new StringBuilder();
                    for (String piece : p.split("\\*", -1)) {
                        if (!regex.isEmpty()) regex.append(".*");
                        regex.append(Pattern.quote(piece));
                    }
                    types.add(Pattern.compile(regex.toString()));
                } else {
                    throw new IllegalArgumentException("\"slots\": '" + p + "' is neither a slot number or range (as 0-26) nor a slot type");
                }
            }
            return new SlotFilter(numbers, List.copyOf(types));
        }

        /** Whether the block's own slot {@code number}, of class {@code type}, is one of them. */
        public boolean test(int number, Class<?> type) {
            if (numbers.get(number)) return true;
            for (Pattern pattern : types) {
                for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                    if (pattern.matcher(c.getSimpleName()).matches() || pattern.matcher(c.getName()).matches()) return true;
                }
            }
            return false;
        }
    }

    /** The front's quarter turns from the block's facing: facing 0, cw 1, back 2, ccw 3. */
    @Nullable
    private static Integer turn(String front) {
        return switch (front.trim().toLowerCase(Locale.ROOT)) {
            case "facing", "" -> 0;
            case "cw" -> 1;
            case "back" -> 2;
            case "ccw" -> 3;
            default -> null;
        };
    }

    /** A string or a list of them (none for null). */
    static List<String> strings(@Nullable JsonElement element) {
        if (element == null || element.isJsonNull()) return List.of();
        if (element.isJsonPrimitive()) return List.of(element.getAsString());
        List<String> out = new ArrayList<>();
        if (element instanceof JsonArray array) {
            for (JsonElement item : array) out.add(item.getAsString());
        }
        return out;
    }

    /**
     * A block id where {@code *} stands for any run of characters ({@code sophisticatedstorage:*barrel}, {@code somemod:*});
     * null when it can't be a block id.
     */
    @Nullable
    public static Pattern idPattern(String text) {
        String trimmed = text.trim().toLowerCase(Locale.ROOT);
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
}
