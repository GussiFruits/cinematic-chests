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
 *   "shape": "front",                   // chest, ender_chest, barrel, shulker, front, top or coffin
 *   "front": "facing",                  // optional: facing (default), back, cw or ccw
 *   "item_turn": 0                      // optional: the item model's quarter turns clockwise (default: as front)
 * }
 * // or { "containers": [ { ... }, { ... } ] }
 * }</pre>
 *
 * @param source   where the rule comes from, for the log and the inspect command: a file's id, or "config"
 * @param requires mod ids that must all be installed for the rule to apply
 * @param turn     quarter turns clockwise (seen from above) from the side the block's facing names to its front
 * @param itemTurn quarter turns clockwise that bring the front of the block's item model to where a vanilla model has its front
 */
public record ContainerRule(String source, List<String> requires, List<Pattern> blocks, Storage shape, int turn, int itemTurn) {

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
        List<Pattern> blocks = new ArrayList<>();
        for (String id : strings(json.get("blocks"))) {
            Pattern pattern = idPattern(id);
            if (pattern == null) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] {}: '{}' is not a block id", source, id);
                return null;
            }
            blocks.add(pattern);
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
        return new ContainerRule(source, requires, List.copyOf(blocks), shape, turn, itemTurn);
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
        return new ContainerRule("config", List.of(), List.of(pattern), shape, turn, itemTurn < 0 ? turn : itemTurn);
    }

    /** Whether the rule applies here: every mod it needs is installed. */
    public boolean applies() {
        for (String mod : requires) {
            if (!com.cinematicchests.platform.Platform.INSTANCE.isModLoaded(mod)) return false;
        }
        return true;
    }

    public boolean matches(ResourceLocation id) {
        String text = id.toString();
        for (Pattern pattern : blocks) {
            if (pattern.matcher(text).matches()) return true;
        }
        return false;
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
