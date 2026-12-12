package com.cinematicchests.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.11 {
/*import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;
//?}

/**
 * How much an item has to shrink to fit a slot. Items are drawn as their models, the way an item frame shows them, at a size
 * meant for models that stay inside one block. Some mods' models reach well past it (furniture whose table top or legs spread
 * wider than a block), and would cover the slots next to theirs. Those are measured and scaled down to a block's size; every
 * other item is left exactly as it is.
 */
final class ItemFit {
    private ItemFit() {}

    /** A block model, as an item frame shows it: one block across, at half scale. */
    private static final float BLOCK_REACH = 0.5f;
    /** A flat (2D) item: its sprite is one block across, at full scale; it's drawn at its own, smaller size. */
    private static final float FLAT_REACH = 1f;
    /** Models a little over a block (a few pixels of overhang) are left alone. */
    private static final float TOLERANCE = 1.1f;

    /** The scale for a model that reaches {@code reach} across as an item frame shows it. */
    private static float fit(float reach, boolean block) {
        float usual = block ? BLOCK_REACH : FLAT_REACH;
        return reach > usual * TOLERANCE ? usual / reach : 1f;
    }

    //? if >=1.21.11 {
    /*// Measured once per item (items with their own components, whose model may differ, each time): models are rebuilt on a
    // resource reload, and the game's item render state measures them as an item frame shows them
    private static final Map<Item, Float> CACHE = new WeakHashMap<>();
    private static final ItemStackRenderState STATE = new ItemStackRenderState();

    /^* 1 for an ordinary item; below 1 for a model larger than a block. ^/
    static float of(ItemStack stack) {
        if (stack.getComponentsPatch().isEmpty()) {
            return CACHE.computeIfAbsent(stack.getItem(), item -> measure(stack));
        }
        return measure(stack);
    }

    private static float measure(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        try {
            mc.getItemModelResolver().updateForTopItem(STATE, stack, ItemDisplayContext.FIXED, mc.level, null, 0);
            AABB box = STATE.getModelBoundingBox();
            float reach = (float) Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize()));
            // nothing measurable (drawn some other way): drawn as it always was
            return reach <= 0 ? 1f : fit(reach, STATE.usesBlockLight());
        } catch (RuntimeException e) {
            return 1f;
        }
    }
    *///?} else {
    // Floats per vertex in a baked quad: position (3), colour, uv (2), light, normal.
    private static final int STRIDE = 8;

    // Measured once per model; models are rebuilt on a resource reload, so the old entries go with them.
    private static final Map<BakedModel, Float> CACHE = new WeakHashMap<>();

    // 1 for an ordinary item; below 1 for a model larger than a block.
    static float of(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model;
        try {
            model = mc.getItemRenderer().getModel(stack, mc.level, null, 0);
        } catch (RuntimeException e) {
            return 1f;
        }
        return CACHE.computeIfAbsent(model, ItemFit::measure);
    }

    private static float measure(BakedModel model) {
        try {
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
            boolean any = false;
            RandomSource random = RandomSource.create(42L);
            for (int d = -1; d < Direction.values().length; d++) {
                Direction side = d < 0 ? null : Direction.values()[d];
                for (BakedQuad quad : model.getQuads(null, side, random)) {
                    int[] v = quad.getVertices();
                    for (int i = 0; i + 2 < v.length; i += STRIDE) {
                        float x = Float.intBitsToFloat(v[i]), y = Float.intBitsToFloat(v[i + 1]), z = Float.intBitsToFloat(v[i + 2]);
                        minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                        minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                        minZ = Math.min(minZ, z); maxZ = Math.max(maxZ, z);
                        any = true;
                    }
                }
            }
            if (!any) {
                // drawn some other way (a block entity's renderer): nothing to measure
                return 1f;
            }
            float extent = Math.max(maxX - minX, Math.max(maxY - minY, maxZ - minZ));
            Vector3f scale = model.getTransforms().getTransform(ItemDisplayContext.FIXED).scale;
            return fit(extent * Math.max(scale.x(), Math.max(scale.y(), scale.z())), model.isGui3d());
        } catch (RuntimeException e) {
            // a model that can't be read this way: drawn as it always was
            return 1f;
        }
    }
    //?}
}
