package com.cinematicchests;

import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The shape of a storage block's scene: where the player works from and how its slots are laid out. Vanilla blocks and modded
 * ones share these; see {@link StorageBlocks} for which block gets which.
 */
public enum Storage {
    /** A chest-shaped box: the lid opens and the items lie on its floor. Single or double. */
    CHEST,
    /** Chest-shaped, but always single. */
    ENDER_CHEST,
    /** Its open top when it faces up, its open front when it faces sideways. */
    BARREL,
    /** A box whose lid lifts: the items sit in the opening between base and lid. Only when it opens upwards. */
    SHULKER_BOX,
    /** Any other block: the items sit upright on its front face. */
    FRONT,
    /** Worked from its front, the items lie on its top, however tall it is (Sophisticated Backpacks' placed backpacks). */
    TOP,
    /**
     * A box two blocks long lying flat (Graveyard's coffins and sarcophagi): worked from a long side, its items lie on its floor
     * in two halves, as in a double chest. Its other half is found through its own part and facing properties.
     */
    COFFIN;

    private static final List<Direction> ANY_SIDE = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    /** The sides the player may work from; empty leaves the block its normal window. Read from the block's own properties. */
    public List<Direction> sides(BlockState state) {
        return switch (this) {
            case CHEST, ENDER_CHEST, FRONT, TOP -> {
                if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                    yield List.of(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
                }
                if (state.hasProperty(BlockStateProperties.FACING)) {
                    Direction facing = state.getValue(BlockStateProperties.FACING);
                    yield facing.getAxis().isHorizontal() ? List.of(facing) : ANY_SIDE;
                }
                yield ANY_SIDE;
            }
            case BARREL -> {
                if (!state.hasProperty(BlockStateProperties.FACING)) yield ANY_SIDE;
                Direction facing = state.getValue(BlockStateProperties.FACING);
                yield facing == Direction.UP ? ANY_SIDE : facing == Direction.DOWN ? List.of() : List.of(facing);
            }
            case SHULKER_BOX -> !state.hasProperty(BlockStateProperties.FACING)
                    || state.getValue(BlockStateProperties.FACING) == Direction.UP ? ANY_SIDE : List.of();
            case COFFIN -> {
                // from either long side: its length runs left to right, as a double chest's does
                Direction facing = facing(state);
                yield facing == null ? ANY_SIDE : List.of(facing.getClockWise(), facing.getCounterClockWise());
            }
        };
    }

    /**
     * The block's horizontal facing, read by the property's name: a mod's own "facing" property is a different object from
     * vanilla's, so it isn't found by {@code hasProperty}.
     */
    @Nullable
    public static Direction facing(BlockState state) {
        for (var property : state.getProperties()) {
            if ("facing".equals(property.getName()) && state.getValue(property) instanceof Direction direction
                    && direction.getAxis().isHorizontal()) {
                return direction;
            }
        }
        return null;
    }

    /** A shape named in the config: chest, ender_chest, barrel, shulker (or shulker_box), front (or panel), top, coffin. */
    @Nullable
    public static Storage parse(String name) {
        return switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "chest" -> CHEST;
            case "ender_chest", "enderchest" -> ENDER_CHEST;
            case "barrel" -> BARREL;
            case "shulker", "shulker_box" -> SHULKER_BOX;
            case "front", "panel" -> FRONT;
            case "top" -> TOP;
            case "coffin", "sarcophagus" -> COFFIN;
            default -> null;
        };
    }
}
