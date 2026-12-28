//? if !fabric {
package com.cinematicchests.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.cinematicchests.CinematicChests;
import com.cinematicchests.LidRule;
import com.cinematicchests.Storage;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
//? if forge {
/*import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;
*///?} else {
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;
//?}

/**
 * Lids opening in their scenes ({@link LidRule}, read from the {@code cinematicchests/lids} files of the resource packs and
 * mods): while a block's lid is open, its own model is left out of its chunk (see {@link HiddenBlocks}) and the block is
 * drawn here instead, quad for quad from the same model (so its colours and whatever else it shows are all there), with the
 * quads of its lid turned about the hinge.
 * <p>
 * A lid runs on its own: a scene only says, frame by frame, that it wants it open ({@link #open}). When nothing does any more
 * (the scene closing, or moving over to the storage beside it, or gone), it comes down by itself; shut, the block goes back
 * into its chunk, and is drawn over it a moment longer while the chunk is rebuilt, so it never blinks out.
 */
public final class Lids {
    private Lids() {}

    /** Where lid files live in a resource pack: {@code assets/<namespace>/cinematicchests/lids/<name>.json}. */
    public static final String FOLDER = CinematicChests.MODID + "/lids";

    /** A block not asked open for this long (ms) closes. */
    private static final long WANTED_MS = 100;
    /** Shut and back in its chunk, a block is drawn over it this long (ms) still, while the chunk is rebuilt. */
    private static final long HANDOVER_MS = 300;
    /** The most a frame moves a lid on (seconds): a hitch holds it back rather than skipping it. */
    private static final double MAX_STEP = 0.05;
    private static final float EPS = 0.002f;

    /** Every lid read, later files first (they win). */
    private static volatile List<LidRule> rules = List.of();
    /** Each block's lids, found once. */
    private static final Map<Block, List<LidRule>> BY_BLOCK = new HashMap<>();

    /** Reads every lid file: the resources were (re)loaded. */
    public static void reload(ResourceManager resources) {
        Map<ResourceLocation, Resource> files = new TreeMap<>(resources.listResources(FOLDER, id -> id.getPath().endsWith(".json")));
        List<LidRule> read = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Resource> file : files.entrySet()) {
            ResourceLocation path = file.getKey();
            String name = path.getPath().substring(FOLDER.length() + 1, path.getPath().length() - ".json".length());
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(path.getNamespace(), name);
            try (Reader reader = file.getValue().openAsReader()) {
                List<LidRule> lids = new ArrayList<>(LidRule.fromFile(id, JsonParser.parseReader(reader)));
                lids.removeIf(lid -> !lid.applies());
                read.addAll(0, lids);
            } catch (Exception e) {
                CinematicChests.LOGGER.warn("[Cinematic Chests] could not read lid file {}: {}", path, e.getMessage());
            }
        }
        rules = List.copyOf(read);
        BACKINGS.clear();
        PAINTED.clear();
        synchronized (BY_BLOCK) {
            BY_BLOCK.clear();
        }
        CinematicChests.LOGGER.info("[Cinematic Chests] {} lid(s) read", read.size());
    }

    /** The lids naming the block, whatever its state, the first to try first. */
    public static List<LidRule> forBlock(Block block) {
        synchronized (BY_BLOCK) {
            return BY_BLOCK.computeIfAbsent(block, b -> {
                ResourceLocation id = BuiltInRegistries.BLOCK.getKey(b);
                return rules.stream().filter(lid -> lid.matches(id)).toList();
            });
        }
    }

    /** The lid for this state, kept shut or not (null for none). */
    public static LidRule lidOf(BlockState state) {
        for (LidRule lid : forBlock(state.getBlock())) {
            if (lid.fits(state)) return lid;
        }
        return null;
    }

    /** The lid a scene on this block opens (null for none, or one this state keeps shut). */
    public static LidRule forState(BlockState state) {
        LidRule lid = lidOf(state);
        return lid == null || lid.keptShut(state) ? null : lid;
    }

    /** A lid being opened, open or closing. */
    private static final class Bag {
        /** Changes with the block's state: an upgrade put in while it is open can give the block another lid. */
        LidRule lid;

        Bag(LidRule lid) {
            this.lid = lid;
        }

        /** How far open, in seconds of the swing. */
        double open;
        long wantedAt;
        boolean hidden;
        long releasedAt = -1;
    }

    private static final Map<BlockPos, Bag> BAGS = new HashMap<>();
    private static long frameAt = -1;

    /** Lids held open by {@code /cinematicchests holdopen}, scene or not. */
    private static final Map<BlockPos, LidRule> HELD = new HashMap<>();

    /** Holds the lid at pos open, or lets it go: true held, false let go, null when the block has no lid that opens. */
    public static Boolean toggleHeld(BlockPos pos, BlockState state) {
        BlockPos key = pos.immutable();
        if (HELD.remove(key) != null) return false;
        LidRule lid = forState(state);
        if (lid == null) return null;
        HELD.put(key, lid);
        return true;
    }

    /** A scene wants the lid at pos open, this frame. */
    public static void open(BlockPos pos, LidRule lid) {
        BAGS.computeIfAbsent(pos.immutable(), p -> new Bag(lid)).wantedAt = Util.getMillis();
    }

    /** Whether the lid at pos is all the way open (the items can come out). */
    public static boolean isOpen(BlockPos pos) {
        Bag bag = BAGS.get(pos);
        return bag != null && bag.open >= bag.lid.time();
    }

    /** The world pass's hook (after entities, as Cinematic Interactions draws its scenes): lids drawn and flushed. */
    public static void renderStage(PoseStack pose, Vec3 camera) {
        if (BAGS.isEmpty() && HELD.isEmpty()) {
            frameAt = -1;
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        render(pose, buffers, camera);
        buffers.endBatch();
    }

    /** Every frame, in the world pass: moves every lid on and draws it ({@code pose} relative to {@code camera}). */
    public static void render(PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
        if (!HELD.isEmpty()) {
            // a held lid whose block changed (broken, its lid now another) is let go
            ClientLevel world = Minecraft.getInstance().level;
            HELD.entrySet().removeIf(e -> world == null || forState(world.getBlockState(e.getKey())) != e.getValue());
            HELD.forEach(Lids::open);
        }
        long now = Util.getMillis();
        double step = frameAt < 0 ? 0 : Math.min((now - frameAt) / 1000.0, MAX_STEP);
        frameAt = now;
        if (BAGS.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        Iterator<Map.Entry<BlockPos, Bag>> it = BAGS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, Bag> entry = it.next();
            BlockPos pos = entry.getKey();
            Bag bag = entry.getValue();
            BlockState state = level == null ? null : level.getBlockState(pos);
            LidRule current = state == null ? null : forState(state);
            if (current == null) {
                // gone (picked up, broken), or kept shut now: nothing to show
                if (bag.hidden) unhide(level, pos);
                it.remove();
                continue;
            }
            if (current != bag.lid) {
                // the block's state changed while open (a sleeping bag put on): the new lid, as far open as the old one was
                bag.open = bag.open / bag.lid.time() * current.time();
                bag.lid = current;
                if (bag.hidden) rebuild(level, pos, state);
            }
            boolean wanted = now - bag.wantedAt < WANTED_MS;
            bag.open = Math.max(0, Math.min(bag.lid.time(), bag.open + (wanted ? step : -step)));
            if (wanted || bag.open > 0) {
                bag.releasedAt = -1;
                if (!bag.hidden) {
                    bag.hidden = true;
                    HIDDEN.put(pos, now);
                    rebuild(level, pos, state);
                }
                draw(pose, buffers, camera, level, pos, state, bag.lid, (float) smoother(bag.open / bag.lid.time()));
            } else {
                if (bag.hidden) {
                    unhide(level, pos);
                    bag.hidden = false;
                    bag.releasedAt = now;
                }
                if (bag.releasedAt >= 0 && now - bag.releasedAt < HANDOVER_MS) {
                    draw(pose, buffers, camera, level, pos, state, bag.lid, 0);
                } else {
                    it.remove();
                }
            }
        }
    }

    /** Leaving the world: nothing is left hidden. */
    public static void clear() {
        HELD.clear();
        BACKINGS.clear();
        PAINTED.clear();
        BAGS.clear();
        HIDDEN.clear();
        frameAt = -1;
    }

    /** Blocks left out of their chunks. */
    private static final Map<BlockPos, Long> HIDDEN = HiddenBlocks.DRAWN;

    private static double smoother(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static void unhide(ClientLevel level, BlockPos pos) {
        if (HIDDEN.remove(pos) != null && level != null) rebuild(level, pos, level.getBlockState(pos));
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera, ClientLevel level, BlockPos pos, BlockState state, LidRule lid, float open) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        BlockEntity entity = level.getBlockEntity(pos);
        ModelData data = model.getModelData(level, pos, state, entity == null ? ModelData.EMPTY : entity.getModelData());
        int light = LevelRenderer.getLightColor(level, pos);

        Direction facing = Storage.facing(state);
        if (facing == null) facing = Direction.NORTH;
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        // the hinge, in the block: the model's back is away from its front
        Vec3 hinge = new Vec3(0.5, lid.hingeY(), 0.5).add(front.scale(0.5 - lid.hingeZ()));
        Quaternionf turn = new Quaternionf().rotateAxis(lid.angle() * open, (float) right.x, 0, (float) right.z);

        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        PoseStack.Pose body = pose.last();
        pose.pushPose();
        pose.translate(hinge.x, hinge.y, hinge.z);
        pose.mulPose(turn);
        pose.translate(-hinge.x, -hinge.y, -hinge.z);
        PoseStack.Pose flap = pose.last();

        RandomSource random = RandomSource.create();
        for (RenderType type : model.getRenderTypes(state, random, data)) {
            VertexConsumer out = buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false));
            for (Direction side : SIDES) {
                random.setSeed(42L);
                for (BakedQuad quad : model.getQuads(state, side, random, data, type)) {
                    boolean onLid = open > 0 && onLid(quad, front, right, lid);
                    if (onLid && quad.getDirection() == Direction.DOWN && lined(quad, lid)) {
                        // a see-through underside: lined instead (below)
                        continue;
                    }
                    if (onLid && lid.blankFaces() != null && blank(quad)) quad = painted(quad, lid.blankFaces());
                    float[] rgb = tint(mc, state, level, pos, quad);
                    if (onLid) put(out, flap, backing(quad), rgb, light);
                    put(out, onLid ? flap : body, quad, rgb, light);
                    if (onLid && quad.getDirection() == Direction.UP) {
                        for (LidRule.Lining lining : lid.linings()) {
                            if (level(quad, lining.top()) && within(quad, right, lining)) {
                                // lined with its top's texture
                                BakedQuad lined = lined(quad, lining.bottom());
                                put(out, flap, backing(lined), rgb, light);
                                put(out, flap, lined, rgb, light);
                            }
                        }
                    }
                }
            }
        }
        pose.popPose();
        pose.popPose();
    }

    private static float[] tint(Minecraft mc, BlockState state, ClientLevel level, BlockPos pos, BakedQuad quad) {
        if (!quad.isTinted()) return new float[] {1, 1, 1};
        int color = mc.getBlockColors().getColor(state, level, pos, quad.getTintIndex());
        return new float[] {(color >> 16 & 0xFF) / 255f, (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f};
    }

    private static void put(VertexConsumer out, PoseStack.Pose pose, BakedQuad quad, float[] rgb, int light) {
        //? if forge {
        /*out.putBulkData(pose, quad, rgb[0], rgb[1], rgb[2], light, OverlayTexture.NO_OVERLAY);
        *///?} else {
        out.putBulkData(pose, quad, rgb[0], rgb[1], rgb[2], 1, light, OverlayTexture.NO_OVERLAY);
        //?}
    }

    /** Whether every corner of the quad is at height y. */
    private static boolean level(BakedQuad quad, float y) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        for (int i = 0; i < 4; i++) {
            if (Math.abs(Float.intBitsToFloat(v[i * stride + 1]) - y) > EPS) return false;
        }
        return true;
    }

    /** Whether the quad is at the underside of one of the lid's linings. */
    private static boolean lined(BakedQuad quad, LidRule lid) {
        for (LidRule.Lining lining : lid.linings()) {
            if (level(quad, lining.bottom())) return true;
        }
        return false;
    }

    /** Whether the quad lies across the lining's width. */
    private static boolean within(BakedQuad quad, Vec3 right, LidRule.Lining lining) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        for (int i = 0; i < 4; i++) {
            float x = Float.intBitsToFloat(v[i * stride]) - 0.5f;
            float z = Float.intBitsToFloat(v[i * stride + 2]) - 0.5f;
            float mx = (float) (x * right.x + z * right.z) + 0.5f;
            // front to back, as onLid has it (the front is the right side turned a quarter anticlockwise)
            float mz = (float) (z * right.x - x * right.z) + 0.5f;
            if (mx < lining.x0() - EPS || mx > lining.x1() + EPS || mz < lining.z0() - EPS || mz > lining.z1() + EPS) return false;
        }
        return true;
    }

    /** A top face, moved down to the lid's underside and turned to face down: the same texture, seen from below. */
    private static BakedQuad lined(BakedQuad top, float bottom) {
        int[] v = top.getVertices();
        int stride = v.length / 4;
        int[] out = new int[v.length];
        for (int i = 0; i < 4; i++) {
            // the corners in reverse order, so the face shows from below
            System.arraycopy(v, (3 - i) * stride, out, i * stride, stride);
            out[i * stride + 1] = Float.floatToRawIntBits(bottom);
            // normal (packed bytes x, y, z): straight down
            out[i * stride + 7] = (-127 & 0xFF) << 8;
        }
        return new BakedQuad(out, top.getTintIndex(), Direction.DOWN, top.getSprite(), top.isShade());
    }

    /**
     * Each lid face's backing, made once. A model is often built in layers, its textures full of see-through pixels that
     * another face covers, or that sit on faces hidden inside it; turned over, a lid shows those, and the world through them.
     * The backing fills them: the same face a hair behind itself, in one colour of its own texture (the opaque pixel nearest
     * the middle of the face, dyed as the face is), so a hole shows the lid's own cloth rather than what's behind it.
     */
    private static final Map<BakedQuad, BakedQuad> BACKINGS = new java.util.IdentityHashMap<>();
    /** How far behind its face a backing is drawn (blocks). */
    private static final float BACKING_GAP = 0.0005f;

    /** Blank faces, painted (see {@link LidRule.BlankFaces}), made once. */
    private static final Map<BakedQuad, BakedQuad> PAINTED = new java.util.IdentityHashMap<>();

    /** Whether the model left the face blank: all its corners on one point of its texture. */
    private static boolean blank(BakedQuad quad) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        for (int i = 1; i < 4; i++) {
            if (v[i * stride + 4] != v[4] || v[i * stride + 5] != v[5]) return false;
        }
        return true;
    }

    private static BakedQuad painted(BakedQuad quad, LidRule.BlankFaces paint) {
        return PAINTED.computeIfAbsent(quad, q -> {
            net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = Minecraft.getInstance()
                    .getTextureAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS).apply(paint.texture());
            int[] v = q.getVertices().clone();
            int stride = v.length / 4;
            // laid flat: the face's two other axes across the texture, a block to the whole of it
            Direction.Axis axis = q.getDirection().getAxis();
            for (int i = 0; i < 4; i++) {
                float x = Float.intBitsToFloat(v[i * stride]), y = Float.intBitsToFloat(v[i * stride + 1]), z = Float.intBitsToFloat(v[i * stride + 2]);
                float a = axis == Direction.Axis.X ? z : x;
                float b = axis == Direction.Axis.Y ? z : 1 - y;
                v[i * stride + 4] = Float.floatToRawIntBits(sprite.getU0() + frac(a) * (sprite.getU1() - sprite.getU0()));
                v[i * stride + 5] = Float.floatToRawIntBits(sprite.getV0() + frac(b) * (sprite.getV1() - sprite.getV0()));
            }
            return new BakedQuad(v, paint.tint(), q.getDirection(), sprite, q.isShade());
        });
    }

    private static float frac(float f) {
        return Math.max(0, Math.min(1, f));
    }

    private static BakedQuad backing(BakedQuad quad) {
        return BACKINGS.computeIfAbsent(quad, Lids::makeBacking);
    }

    private static BakedQuad makeBacking(BakedQuad quad) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        float[][] p = new float[4][3];
        float u = 0, w = 0;
        for (int i = 0; i < 4; i++) {
            for (int a = 0; a < 3; a++) p[i][a] = Float.intBitsToFloat(v[i * stride + a]);
            u += Float.intBitsToFloat(v[i * stride + 4]) / 4;
            w += Float.intBitsToFloat(v[i * stride + 5]) / 4;
        }
        // the face's normal, from its corners (anticlockwise, seen from the front)
        float ax = p[2][0] - p[0][0], ay = p[2][1] - p[0][1], az = p[2][2] - p[0][2];
        float bx = p[3][0] - p[1][0], by = p[3][1] - p[1][1], bz = p[3][2] - p[1][2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length < 1e-6f) return quad;
        nx /= length;
        ny /= length;
        nz /= length;
        // the opaque pixel of its texture nearest the face's middle
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = quad.getSprite();
        var contents = sprite.contents();
        int width = contents.width(), height = contents.height();
        float spanU = sprite.getU1() - sprite.getU0(), spanV = sprite.getV1() - sprite.getV0();
        int cx = Math.max(0, Math.min(width - 1, (int) ((u - sprite.getU0()) / spanU * width)));
        int cy = Math.max(0, Math.min(height - 1, (int) ((w - sprite.getV0()) / spanV * height)));
        int bestX = -1, bestY = -1, best = Integer.MAX_VALUE;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int d = (x - cx) * (x - cx) + (y - cy) * (y - cy);
                if (d < best && !contents.isTransparent(0, x, y)) {
                    best = d;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        if (bestX < 0) return quad;
        float pu = sprite.getU0() + (bestX + 0.5f) / width * spanU;
        float pv = sprite.getV0() + (bestY + 0.5f) / height * spanV;
        int[] out = v.clone();
        for (int i = 0; i < 4; i++) {
            out[i * stride] = Float.floatToRawIntBits(p[i][0] - nx * BACKING_GAP);
            out[i * stride + 1] = Float.floatToRawIntBits(p[i][1] - ny * BACKING_GAP);
            out[i * stride + 2] = Float.floatToRawIntBits(p[i][2] - nz * BACKING_GAP);
            out[i * stride + 4] = Float.floatToRawIntBits(pu);
            out[i * stride + 5] = Float.floatToRawIntBits(pv);
        }
        return new BakedQuad(out, quad.getTintIndex(), quad.getDirection(), sprite, quad.isShade());
    }

    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    /** The chunk around pos rebuilt at once (on the next frame), not in the background, so the block is never gone or doubled for long. */
    private static void rebuild(ClientLevel level, BlockPos pos, BlockState state) {
        Minecraft.getInstance().levelRenderer.blockChanged(level, pos, state, state, 8);
    }

    /** Whether every corner of the quad lies in the lid's box, the model turned back to facing north. */
    private static boolean onLid(BakedQuad quad, Vec3 front, Vec3 right, LidRule lid) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        float[] corners = new float[12];
        for (int i = 0; i < 4; i++) {
            float x = Float.intBitsToFloat(v[i * stride]) - 0.5f;
            float y = Float.intBitsToFloat(v[i * stride + 1]);
            float z = Float.intBitsToFloat(v[i * stride + 2]) - 0.5f;
            float mx = (float) (x * right.x + z * right.z) + 0.5f;
            float mz = (float) -(x * front.x + z * front.z) + 0.5f;
            corners[i * 3] = mx;
            corners[i * 3 + 1] = y;
            corners[i * 3 + 2] = mz;
        }
        for (float[] box : lid.parts()) {
            if (inside(corners, box)) return true;
        }
        return false;
    }

    private static boolean inside(float[] corners, float[] box) {
        for (int i = 0; i < 4; i++) {
            float x = corners[i * 3], y = corners[i * 3 + 1], z = corners[i * 3 + 2];
            if (x < box[0] - EPS || x > box[3] + EPS || y < box[1] - EPS || y > box[4] + EPS || z < box[2] - EPS || z > box[5] + EPS) return false;
        }
        return true;
    }
}
//?}
