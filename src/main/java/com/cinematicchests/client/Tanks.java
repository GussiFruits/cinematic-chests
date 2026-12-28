package com.cinematicchests.client;

import com.cinematicchests.CinematicChests;
import com.cinematicchests.platform.ClientPlatform;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * A storage block's fluid tanks, as its scene shows them: read on the client through the loader's own fluid handler (what
 * pipes use), from the sides a container file's {@code "tanks"} names. A block that doesn't send its tanks to players shows
 * them empty.
 */
public final class Tanks {
    private Tanks() {}

    /** One tank: its fluid (empty for none), amount and capacity in millibuckets, tint (ARGB, -1 for none), and the fluid's name. */
    public record Tank(Fluid fluid, long amount, long capacity, int tint, Component name) {
        public boolean isEmpty() {
            return amount <= 0 || fluid == Fluids.EMPTY;
        }

        public float fill() {
            return capacity <= 0 ? 0 : Math.max(0f, Math.min(1f, amount / (float) capacity));
        }

        public int color() {
            return Tanks.color(fluid, tint);
        }

        public Component line() {
            return Component.literal(amount + " / " + capacity + " mB")
                    .append(isEmpty() ? Component.empty() : Component.literal(" ").append(name));
        }
    }

    /**
     * A tank found on one side of the block: -1 its gauge stands on the left of the slots, 1 on the right; {@code from}, the
     * block's side it was read through (null: the block as a whole), which a click on the gauge pours through too.
     */
    public record Placed(Tank tank, int side, @Nullable Direction from) {}

    /**
     * A fluid's colour: its tint, or for an untinted fluid (lava, most modded ones) its block's colour on a map; water's blue
     * for none.
     */
    public static int color(Fluid fluid, int tint) {
        if (fluid == Fluids.EMPTY) return 0xFF3F76E4;
        if (tint != -1 && (tint & 0xFFFFFF) != 0xFFFFFF) return 0xFF000000 | tint;
        if (fluid.isSame(Fluids.LAVA)) return 0xFFE8641E;
        try {
            int map = fluid.defaultFluidState().createLegacyBlock().getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
            if (map != 0) return 0xFF000000 | map;
        } catch (RuntimeException e) {
            // a fluid without a block of its own
        }
        return 0xFFB0B0B0;
    }

    /**
     * The tanks named by {@code sides} (a container file's "tanks": "auto", "" for none, or sides as seen standing at the
     * front, "left,right"), for the block at {@code pos} whose front faces {@code front}. "auto" reads the block as a whole.
     */
    public static List<Placed> read(Level level, BlockPos pos, Direction front, String sides) {
        if (sides.isEmpty()) return List.of();
        List<Placed> out = new ArrayList<>();
        List<Direction> seen = new ArrayList<>();
        for (String name : sides.split(",")) {
            String side = name.trim();
            Direction d = switch (side) {
                case "front" -> front;
                case "back" -> front.getOpposite();
                // standing at the front, looking at it
                case "left" -> front.getClockWise();
                case "right" -> front.getCounterClockWise();
                case "top" -> Direction.UP;
                case "bottom" -> Direction.DOWN;
                default -> null;
            };
            if (seen.contains(d)) continue;
            seen.add(d);
            for (Tank tank : tanks(level, pos, d)) out.add(new Placed(tank, "left".equals(side) ? -1 : 1, d));
        }
        return out;
    }

    private static List<Tank> tanks(Level level, BlockPos pos, @Nullable Direction side) {
        try {
            return ClientPlatform.INSTANCE.tanks(level, pos, side);
        } catch (RuntimeException | LinkageError e) {
            // a mod's fluid handler that can't answer for this side
            CinematicChests.LOGGER.debug("[Cinematic Chests] no tanks at {} ({}): {}", pos, side, e.toString());
            return List.of();
        }
    }
}
