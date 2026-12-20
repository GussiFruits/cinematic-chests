//? if !fabric {
package com.cinematicchests.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackBlock;
import org.joml.Quaternionf;
//? if forge {
/*import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.client.model.data.ModelData;
*///?} else {
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;
//?}

/**
 * A placed Sophisticated backpack opening in its scene: while its flap is open, the block's own model is left out of its chunk
 * (see {@link HiddenBlocks}) and the bag is drawn here instead, quad for quad from the same model (so its colours, upgrades and
 * tanks are all there), with its flap (the lip and its trims, the straps over it and the handle on top) turned over its back
 * edge to hang down the back. The clips stay on the body, so the straps come unbuckled.
 * <p>
 * The bag runs on its own: a scene only says, frame by frame, that it wants it open ({@link #open}). When nothing does any
 * more (the scene closing, or moving over to the storage beside it, or gone), the flap comes down by itself; shut, the bag
 * goes back into its chunk, and is drawn over it a moment longer while the chunk is rebuilt, so it never blinks out.
 */
public final class BagFlap {
    private BagFlap() {}

    /**
     * How far the flap turns, open: right over, to hang down the bag's back (a little off it), out of the way of the slots on
     * top and with its inside, never meant to be seen, turned away.
     */
    private static final float OPEN_ANGLE = (float) Math.toRadians(265);
    /** Seconds the flap takes to open, and to close. */
    private static final double SWING_TIME = 0.5;
    /** A bag not asked open for this long (ms) closes. */
    private static final long WANTED_MS = 100;
    /** Shut and back in its chunk, a bag is drawn over it this long (ms) still, while the chunk is rebuilt. */
    private static final long HANDOVER_MS = 300;
    /** The most a frame moves the flap on (seconds): a hitch holds it back rather than skipping it. */
    private static final double MAX_STEP = 0.05;

    // The flap in the model's own frame (sixteenths, the bag facing north): the lip, its trims, the straps over it and the
    // carry handle on top of it, not the clips below or the body under it.
    private static final float X0 = 3.25f / 16, X1 = 12.75f / 16;
    private static final float Y0 = 8.25f / 16, Y1 = 14.5f / 16;
    private static final float Z0 = 4.5f / 16, Z1 = 11.25f / 16;
    /** The hinge: the lip's back top edge. */
    private static final float HINGE_Y = 13.25f / 16, HINGE_Z = 10.75f / 16;
    /** The lip, between its trims: its top at the hinge's height, its underside (never meant to be seen, see-through) below. */
    private static final float LIP_X0 = 4.25f / 16, LIP_X1 = 11.75f / 16, LIP_BOTTOM = 9.25f / 16;
    private static final float EPS = 0.002f;

    /** A bag being opened, open or closing. */
    private static final class Bag {
        /** How far open, in seconds of the swing. */
        double open;
        long wantedAt;
        boolean hidden;
        long releasedAt = -1;
    }

    private static final Map<BlockPos, Bag> BAGS = new HashMap<>();
    private static long frameAt = -1;

    /** Whether a scene on this block opens a flap: a placed backpack (one with a sleeping bag strapped over the flap stays shut). */
    public static boolean opens(BlockState state) {
        if (!(state.getBlock() instanceof BackpackBlock)) return false;
        return !state.hasProperty(BackpackBlock.SLEEPING_BAG) || !state.getValue(BackpackBlock.SLEEPING_BAG);
    }

    /** A scene wants the bag at pos open, this frame. */
    public static void open(BlockPos pos) {
        BAGS.computeIfAbsent(pos.immutable(), p -> new Bag()).wantedAt = Util.getMillis();
    }

    /** Whether the bag at pos is all the way open (its items can come out). */
    public static boolean isOpen(BlockPos pos) {
        Bag bag = BAGS.get(pos);
        return bag != null && bag.open >= SWING_TIME;
    }

    /** The world pass's hook (after entities, as Cinematic Interactions draws its scenes): bags drawn and flushed. */
    public static void renderStage(PoseStack pose, Vec3 camera) {
        if (BAGS.isEmpty()) {
            frameAt = -1;
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        render(pose, buffers, camera);
        buffers.endBatch();
    }

    /** Every frame, in the world pass: moves every bag's flap on and draws it ({@code pose} relative to {@code camera}). */
    public static void render(PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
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
            if (state == null || !opens(state)) {
                // gone (picked up, broken, put back on): nothing to show
                if (bag.hidden) unhide(level, pos);
                it.remove();
                continue;
            }
            boolean wanted = now - bag.wantedAt < WANTED_MS;
            bag.open = Math.max(0, Math.min(SWING_TIME, bag.open + (wanted ? step : -step)));
            if (wanted || bag.open > 0) {
                bag.releasedAt = -1;
                if (!bag.hidden) {
                    bag.hidden = true;
                    HIDDEN.put(pos, now);
                    rebuild(level, pos, state);
                }
                draw(pose, buffers, camera, level, pos, state, (float) smoother(bag.open / SWING_TIME));
            } else {
                if (bag.hidden) {
                    unhide(level, pos);
                    bag.hidden = false;
                    bag.releasedAt = now;
                }
                if (bag.releasedAt >= 0 && now - bag.releasedAt < HANDOVER_MS) {
                    draw(pose, buffers, camera, level, pos, state, 0);
                } else {
                    it.remove();
                }
            }
        }
    }

    /** Leaving the world: nothing is left hidden. */
    public static void clear() {
        BAGS.clear();
        HIDDEN.clear();
        frameAt = -1;
    }

    /** Bags left out of their chunks. */
    private static final Map<BlockPos, Long> HIDDEN = HiddenBlocks.DRAWN;

    private static double smoother(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static void unhide(ClientLevel level, BlockPos pos) {
        if (HIDDEN.remove(pos) != null && level != null) rebuild(level, pos, level.getBlockState(pos));
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, Vec3 camera, ClientLevel level, BlockPos pos, BlockState state, float open) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        BlockEntity entity = level.getBlockEntity(pos);
        ModelData data = model.getModelData(level, pos, state, entity == null ? ModelData.EMPTY : entity.getModelData());
        int light = LevelRenderer.getLightColor(level, pos);

        Direction facing = state.getValue(BackpackBlock.FACING);
        Vec3 front = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 right = Vec3.atLowerCornerOf(facing.getClockWise().getNormal());
        // the hinge, in the block: the model's back is away from its front
        Vec3 hinge = new Vec3(0.5, HINGE_Y, 0.5).add(front.scale(0.5 - HINGE_Z));
        Quaternionf turn = new Quaternionf().rotateAxis(OPEN_ANGLE * open, (float) right.x, 0, (float) right.z);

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
                    boolean onFlap = open > 0 && onFlap(quad, front, right);
                    if (onFlap && quad.getDirection() == Direction.DOWN && level(quad, LIP_BOTTOM)) {
                        // the lip's see-through underside: lined instead (below)
                        continue;
                    }
                    float[] rgb = tint(mc, state, level, pos, quad);
                    put(out, onFlap ? flap : body, quad, rgb, light);
                    if (onFlap && quad.getDirection() == Direction.UP && level(quad, HINGE_Y) && onLip(quad, right)) {
                        // lined with the cloth of its top
                        put(out, flap, lining(quad), rgb, light);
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

    /** Whether the quad lies between the lip's trims (not on a trim or a strap end). */
    private static boolean onLip(BakedQuad quad, Vec3 right) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        for (int i = 0; i < 4; i++) {
            float x = Float.intBitsToFloat(v[i * stride]) - 0.5f;
            float z = Float.intBitsToFloat(v[i * stride + 2]) - 0.5f;
            float mx = (float) (x * right.x + z * right.z) + 0.5f;
            if (mx < LIP_X0 - EPS || mx > LIP_X1 + EPS) return false;
        }
        return true;
    }

    /** The lip's top face, moved down to its underside and turned to face down: the same cloth, seen from below. */
    private static BakedQuad lining(BakedQuad top) {
        int[] v = top.getVertices();
        int stride = v.length / 4;
        int[] out = new int[v.length];
        for (int i = 0; i < 4; i++) {
            // the corners in reverse order, so the face shows from below
            System.arraycopy(v, (3 - i) * stride, out, i * stride, stride);
            out[i * stride + 1] = Float.floatToRawIntBits(LIP_BOTTOM);
            // normal (packed bytes x, y, z): straight down
            out[i * stride + 7] = (-127 & 0xFF) << 8;
        }
        return new BakedQuad(out, top.getTintIndex(), Direction.DOWN, top.getSprite(), top.isShade());
    }

    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    /** The chunk around pos rebuilt at once (on the next frame), not in the background, so the bag is never gone or doubled for long. */
    private static void rebuild(ClientLevel level, BlockPos pos, BlockState state) {
        Minecraft.getInstance().levelRenderer.blockChanged(level, pos, state, state, 8);
    }

    /** Whether every corner of the quad lies in the flap, the model turned back to facing north. */
    private static boolean onFlap(BakedQuad quad, Vec3 front, Vec3 right) {
        int[] v = quad.getVertices();
        int stride = v.length / 4;
        for (int i = 0; i < 4; i++) {
            float x = Float.intBitsToFloat(v[i * stride]) - 0.5f;
            float y = Float.intBitsToFloat(v[i * stride + 1]);
            float z = Float.intBitsToFloat(v[i * stride + 2]) - 0.5f;
            float mx = (float) (x * right.x + z * right.z) + 0.5f;
            float mz = (float) -(x * front.x + z * front.z) + 0.5f;
            if (mx < X0 - EPS || mx > X1 + EPS || y < Y0 - EPS || y > Y1 + EPS || mz < Z0 - EPS || mz > Z1 + EPS) return false;
        }
        return true;
    }
}
//?}
