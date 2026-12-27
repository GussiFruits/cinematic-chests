package com.cinematicchests;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * A block whose own model has a part that swings open in its scene (a backpack's flap, a crate's lid), before the items come
 * out: one family of blocks, from a lid file of a resource pack (or a mod's jar).
 * <p>
 * A lid file, {@code assets/<namespace>/cinematicchests/lids/<name>.json}, holds one lid or a list of them. Sizes are in
 * sixteenths of a block, in the block model's own frame with its front facing north (z 0 is the front, z 16 the back):
 * <pre>{@code
 * {
 *   "requires": "somemod",                            // optional: a mod id (or a list of them) that must be installed
 *   "blocks": ["somemod:*_crate"],                    // block ids; * matches any run of characters
 *   "when": { "type": "single" },                     // optional: block states this lid is for (all of them)
 *   "unless": { "locked": "true" },                   // optional: block states that keep the lid shut (any of them)
 *   "part": { "from": [1, 12, 1], "to": [15, 16, 15] }, // the box the lid's faces lie in (or "parts": a list of boxes)
 *   "hinge": { "y": 16, "z": 15 },                    // the line it turns about, along the block's width
 *   "angle": 110,                                     // optional: degrees it turns, over the hinge towards the back (default 100)
 *   "time": 0.5,                                      // optional: seconds it takes to open, and to close (default 0.5)
 *   "lining": { "x": [2, 14], "top": 16, "bottom": 13 }, // optional: an underside drawn with its top's texture (or a list;
 *                                                       // "z": [from, to] narrows it front to back too)
 *   "blank_faces": { "texture": "somemod:block/crate", "tint": 0 } // optional: what to paint faces the model left blank
 * }
 * // or { "lids": [ { ... }, { ... } ] }
 * }</pre>
 * A face of the model is on the lid when all its corners lie in one of the lid's boxes. The block's facing is read from its
 * {@code facing} property (north if it has none). Several lids can name the same block, told apart by {@code when}: the
 * first that fits its state is used (a later file's before an earlier one's).
 *
 * @param parts  the lid's boxes, each {lower x, y, z, upper x, y, z}, in blocks
 * @param angle  radians it turns, open
 * @param time   seconds it takes to open
 * @param linings none for none
 * @param blankFaces null to leave them as they are
 */
public record LidRule(String source, List<String> requires, List<Pattern> blocks, Map<String, String> when, Map<String, String> unless,
                      List<float[]> parts, float hingeY, float hingeZ, float angle, double time, List<Lining> linings,
                      @Nullable BlankFaces blankFaces) {

    /**
     * Faces a model leaves blank because they're never meant to be seen (a face inside the lid, given no texture to speak of:
     * a single pixel of it, and no tint), which an opened lid shows: painted instead with {@code texture} laid flat over them
     * (a block texture's id, as {@code somemod:block/crate}), tinted as the model's faces with tint index {@code tint} are
     * (-1 for none).
     */
    public record BlankFaces(ResourceLocation texture, int tint) {}

    /**
     * A lid whose underside isn't meant to be seen (a flap of cloth with no inside to its model): its faces at {@code bottom}
     * are left out, and the faces of its top at {@code top} between {@code x0} and {@code x1} are drawn again at {@code bottom},
     * facing down. In blocks.
     */
    public record Lining(float x0, float x1, float z0, float z1, float top, float bottom) {}

    /** The lids of one file; a lid it can't read is left out, and said so. */
    public static List<LidRule> fromFile(ResourceLocation file, JsonElement json) {
        List<LidRule> lids = new ArrayList<>();
        String source = file.toString();
        if (json.isJsonObject() && json.getAsJsonObject().has("lids")) {
            JsonElement list = json.getAsJsonObject().get("lids");
            if (!list.isJsonArray()) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] {}: \"lids\" must be a list", source);
                return lids;
            }
            int i = 0;
            for (JsonElement element : list.getAsJsonArray()) {
                LidRule lid = fromJson(source + "#" + i++, element);
                if (lid != null) lids.add(lid);
            }
        } else {
            LidRule lid = fromJson(source, json);
            if (lid != null) lids.add(lid);
        }
        return lids;
    }

    @Nullable
    private static LidRule fromJson(String source, JsonElement element) {
        try {
            if (!element.isJsonObject()) throw new IllegalArgumentException("a lid must be an object");
            JsonObject json = element.getAsJsonObject();
            List<Pattern> blocks = new ArrayList<>();
            for (String id : ContainerRule.strings(json.get("blocks"))) {
                Pattern pattern = ContainerRule.idPattern(id);
                if (pattern == null) throw new IllegalArgumentException("'" + id + "' is not a block id");
                blocks.add(pattern);
            }
            if (blocks.isEmpty()) throw new IllegalArgumentException("no \"blocks\"");
            Map<String, String> when = states(json, "when");
            Map<String, String> unless = states(json, "unless");
            List<float[]> parts = new ArrayList<>();
            if (json.has("part")) parts.add(box(json.getAsJsonObject("part")));
            if (json.has("parts")) {
                for (JsonElement part : json.getAsJsonArray("parts")) parts.add(box(part.getAsJsonObject()));
            }
            if (parts.isEmpty()) throw new IllegalArgumentException("no \"part\"");
            if (!json.has("hinge")) throw new IllegalArgumentException("no \"hinge\"");
            JsonObject hinge = json.getAsJsonObject("hinge");
            float hingeY = hinge.get("y").getAsFloat() / 16;
            float hingeZ = hinge.get("z").getAsFloat() / 16;
            float angle = (float) Math.toRadians(json.has("angle") ? json.get("angle").getAsDouble() : 100);
            double time = json.has("time") ? json.get("time").getAsDouble() : 0.5;
            if (!(time > 0)) throw new IllegalArgumentException("\"time\" must be above 0");
            List<Lining> linings = new ArrayList<>();
            if (json.has("lining")) {
                JsonElement l = json.get("lining");
                if (l.isJsonArray()) {
                    for (JsonElement each : l.getAsJsonArray()) linings.add(lining(each.getAsJsonObject()));
                } else {
                    linings.add(lining(l.getAsJsonObject()));
                }
            }
            return new LidRule(source, ContainerRule.strings(json.get("requires")), List.copyOf(blocks), when, unless,
                    List.copyOf(parts), hingeY, hingeZ, angle, time, List.copyOf(linings), blankFaces(json));
        } catch (RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] {}: {}", source, e.getMessage());
            return null;
        }
    }

    @Nullable
    private static BlankFaces blankFaces(JsonObject json) {
        if (!json.has("blank_faces")) return null;
        JsonObject b = json.getAsJsonObject("blank_faces");
        ResourceLocation texture = ResourceLocation.tryParse(b.get("texture").getAsString());
        if (texture == null) throw new IllegalArgumentException("\"blank_faces.texture\" is not a texture id");
        return new BlankFaces(texture, b.has("tint") ? b.get("tint").getAsInt() : -1);
    }

    private static Lining lining(JsonObject l) {
        JsonArray x = l.getAsJsonArray("x");
        // optional: front to back too (default the whole block), to leave out another top at the same height
        JsonArray z = l.has("z") ? l.getAsJsonArray("z") : null;
        return new Lining(x.get(0).getAsFloat() / 16, x.get(1).getAsFloat() / 16,
                z == null ? 0 : z.get(0).getAsFloat() / 16, z == null ? 1 : z.get(1).getAsFloat() / 16,
                l.get("top").getAsFloat() / 16, l.get("bottom").getAsFloat() / 16);
    }

    private static Map<String, String> states(JsonObject json, String name) {
        Map<String, String> states = new LinkedHashMap<>();
        if (json.has(name)) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject(name).entrySet()) {
                states.put(e.getKey(), e.getValue().getAsString());
            }
        }
        return Map.copyOf(states);
    }

    private static float[] box(JsonObject part) {
        float[] from = point(part.get("from"), "part.from");
        float[] to = point(part.get("to"), "part.to");
        return new float[] {from[0], from[1], from[2], to[0], to[1], to[2]};
    }

    private static float[] point(@Nullable JsonElement element, String name) {
        if (element == null || !element.isJsonArray() || element.getAsJsonArray().size() != 3) {
            throw new IllegalArgumentException("\"" + name + "\" must be [x, y, z]");
        }
        JsonArray a = element.getAsJsonArray();
        return new float[] {a.get(0).getAsFloat() / 16, a.get(1).getAsFloat() / 16, a.get(2).getAsFloat() / 16};
    }

    /** Whether the lid applies here: every mod it needs is installed. */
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

    /** Whether this lid is for this state: it has every state {@code when} names (a property it lacks doesn't count). */
    public boolean fits(BlockState state) {
        if (when.isEmpty()) return true;
        int found = 0;
        for (Property<?> property : state.getProperties()) {
            String wanted = when.get(property.getName());
            if (wanted == null) continue;
            if (!wanted.equalsIgnoreCase(name(state, property))) return false;
            found++;
        }
        return found == when.size();
    }

    /** Whether this state keeps the lid shut (see {@code unless}). */
    public boolean keptShut(BlockState state) {
        if (unless.isEmpty()) return false;
        for (Property<?> property : state.getProperties()) {
            String wanted = unless.get(property.getName());
            if (wanted != null && wanted.equalsIgnoreCase(name(state, property))) return true;
        }
        return false;
    }

    private static <T extends Comparable<T>> String name(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
