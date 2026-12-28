package com.cinematicchests.client;

import com.cinematicchests.ChestConfig;
import com.cinematicchests.Storage;
import com.cinematicchests.StorageBlocks;
import com.cinematicchests.platform.ClientPlatform;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dyslexic.cinematic.api.client.AddonMenuStation;
import dev.dyslexic.cinematic.client.Anim;
import dev.dyslexic.cinematic.client.CameraRig;
import dev.dyslexic.cinematic.client.ItemPlacer;
import dev.dyslexic.cinematic.client.Picking;
import dev.dyslexic.cinematic.client.Scene;
import dev.dyslexic.cinematic.client.SceneScreen;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
//? if >=1.21.11 {
/*import dev.dyslexic.cinematic.client.SceneBuffers;
*///?} else {
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;

/**
 * A storage block worked as a Cinematic Interactions scene. The block's real menu is open underneath (its lid opens for
 * everyone, as in vanilla); every touch is an ordinary slot click on that menu, so nothing about storing items changes.
 * <ul>
 * <li>Chest-shaped blocks: the player leans over the open chest and the items lie on its floor. A double chest shows each half's
 * slots in that half.</li>
 * <li>A barrel facing up: the items lie in its open top. Facing sideways: they sit in its open front, upright.</li>
 * <li>A shulker box facing up: the items sit upright in the opening between its base and its lifted lid.</li>
 * <li>Any other block: the items sit upright on its front face.</li>
 * </ul>
 * The slots are laid out as the block's own window lays them out (read from the menu's slot positions), so a 9x3 chest, a
 * 9x6 double chest and a modded 12x9 chest all look like their windows.
 */
public final class StorageScene<M extends AbstractContainerMenu> extends AddonMenuStation<M> {
    enum Style { BOX, TOP, FACE, FLOAT }

    /** Hand height over a surface item, and how far in front of it the fist stays (as at the crafter). */
    private static final double HAND_Y = 0.062, ITEM_REACH = 0.075;
    /**
     * Height over the block's bottom where the items lie inside a chest: on the dark top face of the chest's base (10 px). The
     * base is drawn as one solid box, so anything lower is hidden inside it.
     */
    private static final double BOX_ITEM_Y = 10 / 16.0 + 0.004;
    /** Height of a coffin's floor: the top of its solid base (11 px). */
    private static final double COFFIN_ITEM_Y = 11 / 16.0 + 0.004;
    /** Degrees a lying item is tipped up towards the player. */
    private static final float FLAT_TILT = 20f;
    /**
     * Rows on a surface lie a little more than a slot's width apart (looked at from above at a slant, that reads as the
     * window's square spacing); spread over the whole chest floor they looked like separate shelves.
     */
    private static final double ROW_PITCH = 1.3;
    /** Rows on an upright face, relative to the slot width. */
    private static final double UPRIGHT_ROW_PITCH = 1.35;
    /** Pixels between slots in a container window. */
    private static final int WINDOW_SLOT = 18;

    /**
     * Where slots can be laid: a plane through {@code center}; {@code u} runs along a row (the player's right), {@code v} towards
     * the first row (away from the player on a surface, up on a face), {@code normal} out of the plane towards the camera.
     * {@code width} along u and {@code depth} along v are the room there is; {@code lying}: a surface looked down on (items lie
     * on it) rather than a face looked at (items stand on it).
     */
    record Surface(Vec3 center, Vec3 u, Vec3 v, Vec3 normal, double width, double depth, boolean lying) {}

    /** Slots laid on a surface: each menu slot index at a column and row. */
    record Grid(Surface at, int cols, int rows, double cellU, double cellV, Map<Integer, int[]> cells, int[] lookup) {
        Vec3 u() { return at.u(); }
        Vec3 v() { return at.v(); }
        Vec3 normal() { return at.normal(); }

        Vec3 cell(int slot) {
            int[] cr = cells.get(slot);
            return point(cr[0], cr[1]);
        }

        /** The middle of column {@code col}, row {@code row} (fractions between them too). */
        Vec3 point(double col, double row) {
            return at.center().add(at.u().scale((col - (cols - 1) / 2.0) * cellU)).add(at.v().scale(((rows - 1) / 2.0 - row) * cellV));
        }

        /** The menu slot under a point of the plane, or -1. */
        int pick(Vec3 hit) {
            Vec3 rel = hit.subtract(at.center());
            double a = rel.dot(at.u()) / cellU + cols / 2.0;
            double b = rows / 2.0 - rel.dot(at.v()) / cellV;
            if (a < 0 || b < 0 || a >= cols || b >= rows) {
                return -1;
            }
            return lookup[(int) b * cols + (int) a];
        }
    }

    private final Storage shape;
    private final Style style;
    /** One surface, or two for a double chest (the combined container's first half, then the second). */
    private final List<Surface> surfaces = new ArrayList<>(2);
    /** The other half of a double chest, or null. */
    @Nullable
    private final BlockPos partner;
    /** Middle of the whole work (between the halves of a double chest). */
    private final Vec3 work;
    /** Middle of the block(s) at the floor: the player stands in front of it. */
    private final Vec3 base;
    /**
     * Something stands on the block (a chest stacked on a chest): there is no leaning in over it, so the slots sit on its front
     * instead, as on a sideways barrel.
     */
    private final boolean roofed;

    /** The slots of the open menu, laid out; built when the menu arrives. */
    private List<Grid> grids = List.of();
    /** The block's own slots in the menu (not the player's inventory), in menu order. */
    private List<Integer> slots = List.of();
    private int laidOutFor = Integer.MIN_VALUE;
    /** Upgrade slots the menu keeps apart (Sophisticated Storage's), hung on the block: null without any. */
    @Nullable
    private UpgradeRack rack;
    /** The rack's slots, as menu indices, in rack order. */
    private List<Integer> rackSlots = List.of();
    private int rackCount = -1;
    /** The storage's own buttons at the end of the rack (sorting), the grid they sit in, and which one is under the cursor. */
    private List<UpgradeRack.Control> rackButtons = List.of();
    @Nullable
    private Grid rackGrid;
    private int rackButtonCount;
    private int hoveredRackButton = -1;
    @Nullable
    private Component lastRackError;
    /** The open upgrade's own slots (its crafting grid, its filter), laid out over the block; null while none is open. */
    @Nullable
    private Grid panel;
    private List<Integer> panelSlots = List.of();
    /** Which upgrade the panel shows (-1: none), and how far the camera has drawn back to show it (0..1). */
    private int panelFor = -1;
    private double panelView;
    /** What the open upgrade can make of its input, to choose from (a stonecutter's shapes); the one under the cursor. */
    private List<ItemStack> choices = List.of();
    private int hoveredChoice = -1;
    /** The open upgrade's buttons (a jukebox's), in a row over its slots; the one under the cursor. */
    private List<UpgradeRack.Control> controls = List.of();
    private int hoveredControl = -1;
    /** Buttons beside single slots (an alchemy filter's condition); the one under the cursor. */
    private List<UpgradeRack.SlotControl> slotControls = List.of();
    private int hoveredSlotControl = -1;
    /** The open upgrade's lines of text (a filter's tags), beside its slots; the one under the cursor. */
    private List<UpgradeRack.Line> lines = List.of();
    private int hoveredLine = -1;
    private int panelKey;
    private static final double LINE_H = 0.032, LINE_W = 0.46;
    /** The lines as shown: each section's header, then a window of its lines scrolled to {@link #lineScroll}. */
    private record Shown(int line, int section, Component text, boolean header) {}
    private List<Shown> shown = List.of();
    private final Map<Integer, Integer> lineScroll = new HashMap<>();
    /** The section under the cursor (for the mouse wheel), or -1. */
    private int hoveredSection = -1;
    private static final int CHOICES_PER_ROW = 10;

    private int hovered = -1;
    /**
     * Pages, for storage bigger than the vanilla chest its shape matches: rows of 9, {@link #ROWS_PER_SURFACE} on each surface,
     * so a page of a single chest (or barrel) looks as a chest does and a page of a double chest as a double chest does.
     */
    private static final int ROWS_PER_SURFACE = 3;

    /**
     * A worn backpack set down in front of the player, while its scene is being started: the near-only check (ReachMixin)
     * lets it through, as it is where the player stands by design.
     */
    @Nullable
    public static BlockPos setDownHere;
    private static final int CHEST_COLS = 9;
    private int page;
    private int pages = 1;
    private List<Integer> layoutOwn = List.of();
    private int[] layoutCol = new int[0], layoutRow = new int[0];
    private int layoutCols, layoutRows;
    /** The page arrow under the cursor: 0 back, 1 on, -1 none. */
    private int hoveredPage = -1;
    /** The search the page last followed, so a new one turns to a page with what is searched for. */
    private String pageFollowed = "";
    /** What is searched for (dimming the rest), "" for nothing; while the search line is open, what it holds. */
    private String search = "";
    private boolean searchOpen;
    /** Which slots match the search, worked out again each tick or when the search changes (Quark's matching reads tooltips). */
    private final Map<Integer, Boolean> matchCache = new HashMap<>();
    private String matchQuery = "";
    /**
     * Seconds the contents have been out (below 0, not yet): counted in steady frame steps from when the menu is here (a lidded block's
     * from when its lid is open), so a hitch holds them back rather than skipping them on.
     */
    private double shownFor = -1;
    /** The scene clock at the last frame step, and that step (see {@link #frameStep}). */
    private double stepAt = -1;
    private double step;
    /** A lid that opens (see Lids) before the items come out; null for none. */
    private com.cinematicchests.LidRule lid;
    /** Which of the block's own slots the scene shows (a container file's "slots"); null for all of them. */
    @Nullable
    private final com.cinematicchests.ContainerRule.SlotFilter slotFilter;
    /** The sides fluid tanks are read from (a container file's "tanks"), the tanks found, and when they were last read. */
    private final String tankSides;
    private List<Tanks.Placed> tanks = List.of();
    private double tanksReadAt = -1;
    /** What the block held when the player stepped away: it settles back in as the scene closes. */
    private Map<Integer, ItemStack> leaving = Map.of();

    /** Work on top higher than this over the feet can't be looked into (the base mod's own limit for work on top). */
    private static final double TOP_REACH_UP = 1.42;

    /**
     * Whether storage worked on top (a chest, a barrel facing up) at {@code pos} is too high to look into from {@code feet}: it
     * is worked from its front instead, as when something stands on it. Measured where the block is shown, which on a Sable
     * ship is not where it is kept.
     */
    public static boolean tooHighForTop(net.minecraft.world.level.Level level, BlockPos pos, double feet) {
        Vec3 work = com.cinematicchests.compat.SubLevels.inWorld(level, Vec3.atBottomCenterOf(pos).add(0, BOX_ITEM_Y, 0));
        return work.y - feet > TOP_REACH_UP;
    }

    public StorageScene(BlockPos pos, Direction side, BlockState state, Storage shape, Class<M> menuType) {
        this(pos, side, state, shape, menuType, false);
    }

    /** {@code high}: worked on top, it would be too high to look into (see {@link #tooHighForTop}). */
    public StorageScene(BlockPos pos, Direction side, BlockState state, Storage shape, Class<M> menuType, boolean high) {
        super(pos, side, menuType, 0);
        this.shape = shape;
        //? if !fabric {
        lid = Lids.forState(state);
        //?} else {
        /*lid = null;
        *///?}
        com.cinematicchests.StorageBlocks.Entry entry = com.cinematicchests.StorageBlocks.get(state);
        slotFilter = entry == null ? null : com.cinematicchests.ContainerRule.SlotFilter.of(entry.slots());
        tankSides = entry == null ? "" : entry.tanks();
        Vec3 up = new Vec3(0, 1, 0);
        boolean facingUp = !state.hasProperty(BlockStateProperties.FACING) || state.getValue(BlockStateProperties.FACING) == Direction.UP;
        partner = shape == Storage.CHEST ? doubleChestPartner(pos, state) : shape == Storage.COFFIN ? coffinPartner(pos, state) : null;
        boolean overhead = high || roofedAt(pos) || partner != null && roofedAt(partner);
        Style natural = switch (shape) {
            case CHEST, ENDER_CHEST, COFFIN -> Style.BOX;
            case BARREL -> facingUp ? Style.TOP : Style.FACE;
            case SHULKER_BOX -> Style.FLOAT;
            case FRONT -> Style.FACE;
            case TOP -> Style.TOP;
        };
        roofed = overhead && natural != Style.FLOAT;
        style = roofed ? Style.FACE : natural;
        if (roofed && natural == Style.BOX) {
            // the chest's front: each half of a double chest carries its own half of the window
            if (partner == null) {
                surfaces.add(chestFront(pos, null, SINGLE_WIDTH));
            } else {
                boolean thisFirst = firstHalf(state);
                BlockPos first = thisFirst ? pos : partner, second = thisFirst ? partner : pos;
                surfaces.add(chestFront(first, second, HALF_WIDTH));
                surfaces.add(chestFront(second, first, HALF_WIDTH));
            }
        } else switch (style) {
            case BOX -> {
                if (partner == null) {
                    surfaces.add(boxSurface(pos, null, SINGLE_WIDTH));
                } else {
                    // the RIGHT-type half is the combined container's first: its slots lie in it, the rest in the other
                    boolean thisFirst = firstHalf(state);
                    BlockPos first = thisFirst ? pos : partner, second = thisFirst ? partner : pos;
                    surfaces.add(boxSurface(first, second, HALF_WIDTH));
                    surfaces.add(boxSurface(second, first, HALF_WIDTH));
                }
            }
            case TOP -> surfaces.add(new Surface(Vec3.atBottomCenterOf(pos).add(0, topOf(pos, state) + 0.003, 0), right(), forward(), up, shape == Storage.TOP ? 0.78 : SINGLE_WIDTH, 0.7, true));
            // at most half a block tall: a big window (a modded 12x9) still fits in view below the inventory drawer at the top
            // a modded front stands a little further out: handles and knobs stick out of some mods' models (Macaw's furniture)
            case FACE -> surfaces.add(new Surface(Vec3.atCenterOf(pos).add(side().scale(shape == Storage.FRONT ? 0.51 : 0.503)), right(), up,
                    side(), SINGLE_WIDTH, 0.5, false));
            // in the gap that opens between the base (8 px) and the lifted lid (whose bottom rises to 12 px), upright, so the
            // contents sit in the opening of the box
            case FLOAT -> surfaces.add(new Surface(Vec3.atBottomCenterOf(pos).add(0, 10 / 16.0, 0).add(side().scale(0.503)), right(), up,
                    side(), 0.9, 0.25, false));
        }
        Vec3 sum = Vec3.ZERO;
        for (Surface surface : surfaces) sum = sum.add(surface.center());
        work = sum.scale(1.0 / surfaces.size());
        base = partner == null ? Vec3.atBottomCenterOf(pos) : Vec3.atBottomCenterOf(pos).add(Vec3.atBottomCenterOf(partner)).scale(0.5);
    }

    /**
     * A chest's front (base and lid, 14 px tall), upright: the slots of a chest that has something on top of it. The strip along
     * its bottom is left to the upgrade rack.
     */
    private Surface chestFront(BlockPos block, @Nullable BlockPos toward, double width) {
        Vec3 center = Vec3.atBottomCenterOf(block).add(0, 0.47, 0).add(side().scale(7 / 16.0 + 0.004));
        if (toward != null) {
            center = center.add(Vec3.atLowerCornerOf(toward.subtract(block)).scale(1 / 16.0));
        }
        return new Surface(center, right(), new Vec3(0, 1, 0), side(), width, 0.6, false);
    }

    /**
     * How high the block's top is: a full block's 1, a shorter one's (a placed backpack) its own height, a taller one's (a
     * backpack with a sleeping bag rolled up on it) above the block.
     */
    private static double topOf(BlockPos pos, BlockState state) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return 1;
        var shape = state.getShape(level, pos);
        double top = shape.isEmpty() ? 1 : shape.max(Direction.Axis.Y);
        // Sophisticated's rolled sleeping bag lies on the bag's top, up to 17.6 px, whatever its shape says
        for (var property : state.getProperties()) {
            if ("sleeping_bag".equals(property.getName()) && Boolean.TRUE.equals(state.getValue(property))) top = Math.max(top, SLEEPING_BAG_TOP);
        }
        return Math.min(1.5, top);
    }

    private static final double SLEEPING_BAG_TOP = 17.75 / 16;

    /** Whether something solid stands on the block (a carpet or a layer of snow leaves room). */
    private static boolean roofedAt(BlockPos pos) {
        Level level = Minecraft.getInstance().level;
        if (level == null) return false;
        BlockPos above = pos.above();
        var shape = level.getBlockState(above).getCollisionShape(level, above);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) > 0.2;
    }

    /** A chest (a block entity, drawn after the scene) worked from its front: its slot squares must be solid. */
    private boolean chestFrontStyle() {
        return roofed && (shape == Storage.CHEST || shape == Storage.ENDER_CHEST || shape == Storage.COFFIN);
    }

    private Surface boxSurface(BlockPos block, @Nullable BlockPos toward, double width) {
        Vec3 center = Vec3.atBottomCenterOf(block).add(0, shape == Storage.COFFIN ? COFFIN_ITEM_Y : BOX_ITEM_Y, 0);
        if (toward != null) {
            // a double chest has no wall at the seam: each half's room is shifted a pixel towards it
            center = center.add(Vec3.atLowerCornerOf(toward.subtract(block)).scale(1 / 16.0));
        }
        return new Surface(center, right(), forward(), new Vec3(0, 1, 0), width, 0.7, true);
    }

    /**
     * The other half of a double chest. Read from the standard chest properties (type and facing) rather than the vanilla chest
     * class, so modded chests that pair up the same way (Sophisticated Storage's) are found too.
     */
    @Nullable
    private static BlockPos doubleChestPartner(BlockPos pos, BlockState state) {
        Level level = Minecraft.getInstance().level;
        if (level == null || !state.hasProperty(BlockStateProperties.CHEST_TYPE) || !state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                || state.getValue(BlockStateProperties.CHEST_TYPE) == ChestType.SINGLE) {
            return null;
        }
        Direction toward = ChestBlock.getConnectedDirection(state);
        BlockPos other = pos.relative(toward);
        BlockState there = level.getBlockState(other);
        boolean joined = there.is(state.getBlock()) && there.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE
                && ChestBlock.getConnectedDirection(there) == toward.getOpposite();
        return joined ? other.immutable() : null;
    }

    /**
     * Whether the block used holds the first half of the window (its top rows). A double chest's first half is its RIGHT-type
     * one; a coffin's is the one on the player's left, so its window reads left to right along it as a double chest's does.
     */
    private boolean firstHalf(BlockState state) {
        if (shape == Storage.COFFIN) {
            return partner == null || Vec3.atLowerCornerOf(partner.subtract(pos)).dot(right()) > 0;
        }
        return ChestBlock.getBlockType(state) == DoubleBlockCombiner.BlockType.FIRST;
    }

    /** A coffin's other half: the block of the same kind next to it along its length, its other part. */
    @Nullable
    private static BlockPos coffinPartner(BlockPos pos, BlockState state) {
        Level level = Minecraft.getInstance().level;
        Direction facing = Storage.facing(state);
        if (level == null || facing == null) {
            return null;
        }
        for (Direction toward : List.of(facing, facing.getOpposite())) {
            BlockPos other = pos.relative(toward);
            BlockState there = level.getBlockState(other);
            if (there.is(state.getBlock()) && Storage.facing(there) == facing && !samePart(state, there)) {
                return other.immutable();
            }
        }
        return null;
    }

    /** Whether two blocks are the same part (head or foot), read by the property's name as the mod's own property is. */
    private static boolean samePart(BlockState a, BlockState b) {
        for (var property : a.getProperties()) {
            if ("part".equals(property.getName())) {
                return b.hasProperty(property) && a.getValue(property).equals(b.getValue(property));
            }
        }
        return false;
    }

    /** The other half of the double chest (or coffin) worked here, or null. */
    @Nullable
    public BlockPos partner() {
        return partner;
    }

    private boolean flat() {
        return style == Style.BOX || style == Style.TOP;
    }

    /** The block's menu; never the player's own inventory (a modded block's scene accepts any menu class). */
    @Nullable
    @Override
    public M menu() {
        M menu = super.menu();
        return menu instanceof InventoryMenu ? null : menu;
    }

    private ItemStack carried() {
        M menu = menu();
        return menu == null ? ItemStack.EMPTY : menu.getCarried();
    }

    // ---- laying out the slots ------------------------------------------------------------------------

    /** Lays the open menu's slots out on the surfaces, once per menu. */
    private void layout() {
        M menu = menu();
        LocalPlayer player = Minecraft.getInstance().player;
        if (menu == null || player == null) {
            return;
        }
        if (menu.containerId != laidOutFor) {
            rack = UpgradeRack.of(menu);
        }
        int upgrades = rack == null ? 0 : rack.count();
        if (menu.containerId == laidOutFor && upgrades == rackCount) {
            return;
        }
        laidOutFor = menu.containerId;
        rackCount = upgrades;
        List<Integer> own = new ArrayList<>();
        int number = 0;
        for (int i = 0; i < menu.slots.size(); i++) {
            Slot candidate = menu.slots.get(i);
            if (candidate.container == player.getInventory()) continue;
            // the block's own slots, counted as a container file's "slots" counts them
            if (slotFilter != null && !slotFilter.test(number, candidate.getClass())) {
                number++;
                continue;
            }
            number++;
            // an upgrade's own controls (a crafting grid...) are menu slots too, but not storage
            if (rack == null || !rack.belongsToUpgrade(candidate)) own.add(i);
        }
        slots = own;
        int n = own.size();
        int[] col = new int[n], row = new int[n];
        int cols = 0, rows = 0;
        boolean fromWindow = n > 0;
        if (fromWindow) {
            // as the window shows them: columns and rows from the slots' pixel positions
            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
            for (int index : own) {
                Slot slot = menu.slots.get(index);
                minX = Math.min(minX, slot.x);
                minY = Math.min(minY, slot.y);
            }
            Set<Integer> taken = new HashSet<>();
            for (int k = 0; k < n; k++) {
                Slot slot = menu.slots.get(own.get(k));
                col[k] = Math.round((slot.x - minX) / (float) WINDOW_SLOT);
                row[k] = Math.round((slot.y - minY) / (float) WINDOW_SLOT);
                cols = Math.max(cols, col[k] + 1);
                rows = Math.max(rows, row[k] + 1);
                fromWindow &= taken.add(row[k] * 1000 + col[k]);
            }
            // slots hidden off screen or laid out irregularly: not a usable grid (a tall scrolling window is fine)
            fromWindow &= cols <= 27 && rows <= 60 && cols * rows <= Math.max(n * 2, 9);
        }
        if (!fromWindow) {
            // in order, in rows as wide as suits the room there is: at least 9 (as a chest's window), wider for a big container
            double room = 0;
            for (Surface surface : surfaces) room += surface.width() / surface.depth();
            int perSurface = (n + surfaces.size() - 1) / surfaces.size();
            cols = Math.max(Math.min(9, Math.max(1, n)), (int) Math.ceil(Math.sqrt(perSurface * room / surfaces.size())));
            rows = Math.max(1, (n + cols - 1) / cols);
            if (surfaces.size() == 2 && rows % 2 == 1) rows++;
            for (int k = 0; k < n; k++) {
                col[k] = k % cols;
                row[k] = k / cols;
            }
        }
        if (n > pageRows() * CHEST_COLS) {
            // bigger than a double chest: in the window's reading order, rows of 9 as a chest's, so every page is a double chest
            Integer[] order = new Integer[n];
            for (int k = 0; k < n; k++) order[k] = k;
            int[] fromCol = col, fromRow = row;
            Arrays.sort(order, (a, b) -> fromRow[a] != fromRow[b] ? Integer.compare(fromRow[a], fromRow[b]) : Integer.compare(fromCol[a], fromCol[b]));
            col = new int[n];
            row = new int[n];
            List<Integer> reading = new ArrayList<>(n);
            for (int k = 0; k < n; k++) {
                reading.add(own.get(order[k]));
                col[k] = k % CHEST_COLS;
                row[k] = k / CHEST_COLS;
            }
            own = reading;
            cols = CHEST_COLS;
            rows = (n + CHEST_COLS - 1) / CHEST_COLS;
        }
        layoutOwn = own;
        layoutCol = col;
        layoutRow = row;
        layoutCols = cols;
        layoutRows = rows;
        pages = rows > pageRows() ? (rows + pageRows() - 1) / pageRows() : 1;
        page = Math.max(0, Math.min(page, pages - 1));
        List<Grid> out = pageGrids();
        List<Integer> hung = new ArrayList<>(upgrades);
        rackGrid = null;
        rackButtonCount = 0;
        if (upgrades > 0) {
            // the upgrades in one row, each a slot of its own; the storage's own buttons (sorting) after them, a gap between
            rackButtonCount = rack.rackControls().size();
            int rackCols = upgrades + (rackButtonCount > 0 ? rackButtonCount + 1 : 0);
            Surface at = rackSurface();
            double cell = Math.min(at.width() / rackCols, 0.1);
            Map<Integer, int[]> cells = new HashMap<>();
            int[] lookup = new int[rackCols];
            Arrays.fill(lookup, -1);
            for (int i = 0; i < upgrades; i++) {
                int index = rack.menuSlot(i);
                hung.add(index);
                cells.put(index, new int[]{i, 0});
                lookup[i] = index;
            }
            rackGrid = new Grid(at, rackCols, 1, cell, cell, cells, lookup);
            out.add(rackGrid);
        }
        rackSlots = hung;
        grids = out;
    }

    /** The rows one page shows: 3 on each of the storage's surfaces. */
    private int pageRows() {
        return ROWS_PER_SURFACE * Math.max(1, Math.min(2, surfaces.size()));
    }

    /** The grids of the page shown: all the rows when there is one page. */
    private List<Grid> pageGrids() {
        int from = pages > 1 ? page * pageRows() : 0;
        int shown = pages > 1 ? pageRows() : layoutRows;
        int cols = layoutCols;
        List<Integer> own = layoutOwn;
        int[] col = layoutCol, row = layoutRow;
        List<Grid> out = new ArrayList<>(3);
        if (surfaces.size() == 2 && shown % 2 == 0) {
            // a double chest: the window's top half lies in the first chest, the bottom half in the second
            int half = shown / 2;
            out.add(grid(paged(surfaces.get(0)), cols, half, own, col, row, from, from + half));
            out.add(grid(paged(surfaces.get(1)), cols, half, own, col, row, from + half, from + shown));
        } else {
            Surface one = surfaces.get(0);
            if (surfaces.size() == 2) {
                // can't be split between the halves: one grid over both
                one = new Surface(work, one.u(), one.v(), one.normal(), 1.7, one.depth(), one.lying());
            }
            out.add(grid(paged(one), cols, shown, own, col, row, from, from + shown));
        }
        return out;
    }

    /** With pages, a surface keeps room at its sides for the page arrows. */
    private Surface paged(Surface at) {
        if (pages <= 1) return at;
        // a double chest's halves widen to a single chest's slots: the arrows' room keeps them apart at the seam
        double width = surfaces.size() == 2 ? SINGLE_WIDTH : at.width();
        return new Surface(at.center(), at.u(), at.v(), at.normal(), width * (1 - 2 * PAGE_ARROW_ROOM), at.depth(), at.lying());
    }

    /** The share of a surface's width each page arrow takes. */
    private static final double PAGE_ARROW_ROOM = 0.09;

    /**
     * How wide a block's slots are laid out: wider than the block itself, so slots and items are big and spill over its edges.
     * A double chest's halves (whose middles are 14 px apart) stay clear of each other at the seam.
     */
    private static final double SINGLE_WIDTH = 1.0, HALF_WIDTH = 0.86;

    /** The storage's own grids (not the rack's). */
    private List<Grid> storageGrids() {
        if (rackGrid == null) return grids;
        List<Grid> own = new ArrayList<>(grids);
        own.remove(rackGrid);
        return own;
    }

    /** Where page arrow {@code which} sits (0 back, on the left; 1 on, on the right), and the grid it belongs to. */
    @Nullable
    private Grid pageArrowGrid(int which) {
        Grid best = null;
        double bestSide = 0;
        for (Grid grid : storageGrids()) {
            double side = grid.at().center().dot(right()) * (which == 0 ? -1 : 1);
            if (best == null || side > bestSide) {
                best = grid;
                bestSide = side;
            }
        }
        return best;
    }

    @Nullable
    private Vec3 pageArrowPoint(int which) {
        Grid grid = pageArrowGrid(which);
        if (grid == null) return null;
        double sign = (which == 0 ? -1 : 1) * Math.signum(grid.at().u().dot(right()) == 0 ? 1 : grid.at().u().dot(right()));
        double out = grid.at().width() / 2 + grid.at().width() / (1 - 2 * PAGE_ARROW_ROOM) * PAGE_ARROW_ROOM / 2;
        return grid.at().center().add(grid.at().u().scale(sign * out));
    }

    private double pageArrowHalf(Grid grid) {
        return Math.min(half(grid) * 0.9, grid.at().width() / (1 - 2 * PAGE_ARROW_ROOM) * PAGE_ARROW_ROOM * 0.42);
    }

    /** Turns to page {@code to} (kept in range); the item in hand stays in hand, to put down on the new page. */
    private void turnTo(int to) {
        int next = Math.max(0, Math.min(pages - 1, to));
        if (next == page) return;
        page = next;
        List<Grid> out = pageGrids();
        if (rackGrid != null) out.add(rackGrid);
        grids = out;
        hovered = -1;
        hoveredPage = -1;
        sound(SoundEvents.BOOK_PAGE_TURN, 0.5f, 1.1f);
    }

    /** The page a storage slot is on. */
    private int pageOf(int slot) {
        int k = layoutOwn.indexOf(slot);
        return k < 0 || pages <= 1 ? 0 : layoutRow[k] / pageRows();
    }

    /** Whether any slot on a page before (-1) or after (1) this one holds what is searched for. */
    private boolean matchesThatWay(int way) {
        if (pages <= 1 || query().isEmpty()) return false;
        for (int index : slots) {
            int at = pageOf(index);
            if ((way < 0 ? at < page : at > page) && !slot(index).isEmpty() && matches(index)) return true;
        }
        return false;
    }

    /**
     * A new search turns to the page with the most of what is searched for. On a tie it stays, when this page is one of them,
     * else it goes to the nearest.
     */
    private void followSearch() {
        String query = query();
        if (pages <= 1 || query.equals(pageFollowed)) return;
        pageFollowed = query;
        if (query.isEmpty()) return;
        int[] count = new int[pages];
        for (int index : slots) {
            if (slot(index).isEmpty() || !matches(index)) continue;
            int at = pageOf(index);
            if (at >= 0 && at < pages) count[at]++;
        }
        int best = page;
        for (int at = 0; at < pages; at++) {
            if (count[at] > count[best] || count[at] == count[best] && count[at] > 0 && Math.abs(at - page) < Math.abs(best - page)) {
                best = at;
            }
        }
        if (count[best] > 0) turnTo(best);
    }

    /**
     * Where the upgrades hang: inside a chest's open lid (it stands upright at the back, its inside towards the player), behind
     * the open top of a barrel, below the slots on a front, on a shulker box's base below the opening.
     */
    private Surface rackSurface() {
        Vec3 up = new Vec3(0, 1, 0);
        return switch (style) {
            case BOX -> new Surface(new Vec3(base.x, base.y + 0.84, base.z).subtract(side().scale(7 / 16.0 - 0.004)), right(), up, side(),
                    partner == null ? 0.8 : 1.6, 0.12, false);
            // just above the slots lying on top (a full block's top, or a backpack's own)
            case TOP -> new Surface(Vec3.atBottomCenterOf(pos).add(0, surfaces.get(0).center().y - pos.getY() + 0.067, 0).subtract(side().scale(0.47)),
                    right(), up, side(), 0.8, 0.12, false);
            case FACE -> chestFrontStyle()
                    ? new Surface(base.add(0, 0.085, 0).add(side().scale(7 / 16.0 + 0.004)), right(), up, side(), partner == null ? 0.8 : 1.6, 0.11, false)
                    : new Surface(surfaces.get(0).center().add(0, -0.32, 0), right(), up, side(), 0.8, 0.12, false);
            case FLOAT -> new Surface(Vec3.atBottomCenterOf(pos).add(0, 0.3, 0).add(side().scale(0.503)), right(), up, side(), 0.8, 0.12, false);
        };
    }

    /** The block's own slots, then the rack's. */
    private List<Integer> allSlots() {
        if (rackSlots.isEmpty() && panelSlots.isEmpty()) return slots;
        List<Integer> all = new ArrayList<>(slots.size() + rackSlots.size() + panelSlots.size());
        all.addAll(slots);
        all.addAll(rackSlots);
        all.addAll(panelSlots);
        return all;
    }

    /**
     * Keeps the panel in step with the upgrade that is open (opened here, or still open from the window): its slots laid out
     * as its tab lays them out, over the block.
     */
    private void updatePanel() {
        try {
            updatePanelNow();
        } catch (RuntimeException e) {
            // another mod's menu not being what was expected must not take the game down: no panel, and say so once
            if (panelFor != Integer.MIN_VALUE) {
                com.cinematicchests.CinematicChests.LOGGER.warn("[Cinematic Chests] could not lay out an upgrade's slots", e);
            }
            panel = null;
            panelSlots = List.of();
            panelFor = Integer.MIN_VALUE;
        }
    }

    private void updatePanelNow() {
        M menu = menu();
        rackButtons = rack == null || menu == null || rackGrid == null ? List.of() : rack.rackControls();
        int open = rack == null || menu == null ? -1 : rack.open();
        choices = open >= 0 && rack != null ? rack.choices(open) : List.of();
        controls = open >= 0 && rack != null ? rack.controls(open) : List.of();
        slotControls = open >= 0 && rack != null ? rack.slotControls(open) : List.of();
        lines = open >= 0 && rack != null ? rack.lines(open) : List.of();
        buildShown();
        int key = open >= 0 && rack != null ? rack.layoutKey(open) : 0;
        if (open == panelFor && key == panelKey) {
            return;
        }
        panelFor = open;
        panelKey = key;
        List<Integer> indices = open < 0 ? List.of() : rack.upgradeSlots(open);
        Map<Integer, int[]> known = open < 0 ? null : rack.layout(open);
        if (known != null) {
            // the mod's arrangement also says which slots to show (a filter's tag-selection slot is not one of them)
            indices = indices.stream().filter(known::containsKey).toList();
        }
        if (indices.isEmpty() || menu == null) {
            panel = null;
            panelSlots = List.of();
            return;
        }
        int n = indices.size();
        int[] col = new int[n], row = new int[n];
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, cols = 0, rows = 0;
        for (int index : indices) {
            // getSlot, not the slot list: the mod keeps upgrade slots past the end of the list, and its getSlot knows them
            minX = Math.min(minX, menu.getSlot(index).x);
            minY = Math.min(minY, menu.getSlot(index).y);
        }
        Set<Integer> taken = new HashSet<>();
        boolean fromWindow = true;
        for (int k = 0; k < n; k++) {
            Slot slot = menu.getSlot(indices.get(k));
            col[k] = Math.round((slot.x - minX) / (float) WINDOW_SLOT);
            row[k] = Math.round((slot.y - minY) / (float) WINDOW_SLOT);
            cols = Math.max(cols, col[k] + 1);
            rows = Math.max(rows, row[k] + 1);
            fromWindow &= taken.add(row[k] * 1000 + col[k]);
        }
        if (known != null) {
            // the mod's own arrangement (its slots wait off screen until its window lays out the tab)
            cols = 0;
            rows = 0;
            for (int k = 0; k < n; k++) {
                int[] cr = known.getOrDefault(indices.get(k), new int[]{k, 0});
                col[k] = cr[0];
                row[k] = cr[1];
                cols = Math.max(cols, col[k] + 1);
                rows = Math.max(rows, row[k] + 1);
            }
        } else if (!fromWindow || cols > 12 || rows > 8) {
            cols = Math.min(9, n);
            rows = (n + cols - 1) / cols;
            for (int k = 0; k < n; k++) {
                col[k] = k % cols;
                row[k] = k / cols;
            }
        }
        Surface at = panelSurface();
        double cell = Math.min(0.1, Math.min(at.width() / cols, at.depth() / rows));
        Map<Integer, int[]> cells = new HashMap<>();
        int[] lookup = new int[cols * rows];
        Arrays.fill(lookup, -1);
        for (int k = 0; k < n; k++) {
            cells.put(indices.get(k), new int[]{col[k], row[k]});
            lookup[row[k] * cols + col[k]] = indices.get(k);
        }
        if (!lines.isEmpty()) {
            // a list beside the slots: the slots move left, the list takes the right
            at = new Surface(at.center().subtract(at.u().scale(at.width() * 0.3)), at.u(), at.v(), at.normal(), at.width(), at.depth(),
                    at.lying());
        }
        panel = new Grid(at, cols, rows, cell, cell, cells, lookup);
        panelSlots = indices;
    }

    /** Where choice {@code k} hangs: in rows over the panel's top, the first row lowest. */
    private Vec3 choicePoint(int k) {
        int perRow = Math.min(CHOICES_PER_ROW, choices.size());
        double pitch = choicePitch();
        int row = k / CHOICES_PER_ROW + controlRows(), col = k % CHOICES_PER_ROW;
        Vec3 top = panel.at().center().add(panel.v().scale(panel.rows() * panel.cellV() / 2 + pitch * 0.9));
        return top.add(panel.u().scale((col - (perRow - 1) / 2.0) * pitch)).add(panel.v().scale(row * pitch));
    }

    private static final int CONTROLS_PER_ROW = 8;

    /** Each button's {row, column, buttons in its row}: a new row for each labelled group (a filter of several), and every 8. */
    private int[][] controlCells() {
        int[][] cells = new int[controls.size()][];
        int row = 0, col = 0;
        for (int k = 0; k < controls.size(); k++) {
            boolean newGroup = k > 0 && !java.util.Objects.equals(controls.get(k).group(), controls.get(k - 1).group());
            if (k > 0 && (col >= CONTROLS_PER_ROW || newGroup)) {
                row++;
                col = 0;
            }
            cells[k] = new int[]{row, col, 0};
            col++;
        }
        for (int[] cell : cells) {
            int inRow = 0;
            for (int[] other : cells) if (other[0] == cell[0]) inRow++;
            cell[2] = inRow;
        }
        return cells;
    }

    /** Where button {@code k} sits: over the panel's top, each row centred, the first row lowest. */
    private Vec3 controlPoint(int k) {
        double pitch = controlPitch();
        int[] cell = controlCells()[k];
        Vec3 top = panel.at().center().add(panel.v().scale(panel.rows() * panel.cellV() / 2 + pitch * 0.85));
        return top.add(panel.u().scale((cell[1] - (cell[2] - 1) / 2.0) * pitch)).add(panel.v().scale(cell[0] * pitch));
    }

    /** Rows the buttons take, for the choices to sit over them. */
    private int controlRows() {
        int rows = 0;
        for (int[] cell : controlCells()) rows = Math.max(rows, cell[0] + 1);
        return rows;
    }

    private double controlPitch() {
        return panel == null ? 0.08 : Math.min(0.09, Math.max(0.07, panel.cellU()));
    }

    /** How many lines of each section show at once: three, two when there are more than two sections (a hopper's two filters). */
    private int visibleLines() {
        int sections = 0;
        for (UpgradeRack.Line line : lines) sections = Math.max(sections, line.section() + 1);
        return sections > 2 ? 2 : 3;
    }

    /** Each section's header, with where the window stands when it scrolls, and the lines in its window. */
    private void buildShown() {
        List<Shown> out = new ArrayList<>();
        int visible = visibleLines();
        for (int j = 0; j < lines.size(); j++) {
            UpgradeRack.Line header = lines.get(j);
            if (!header.header()) continue;
            List<Integer> body = new ArrayList<>();
            for (int k = j + 1; k < lines.size() && !lines.get(k).header() && lines.get(k).section() == header.section(); k++) body.add(k);
            int n = body.size();
            int offset = Math.max(0, Math.min(lineScroll.getOrDefault(header.section(), 0), n - visible));
            lineScroll.put(header.section(), offset);
            Component title = header.text();
            if (n > visible) {
                title = title.copy().append(" " + (offset + 1) + "\u2013" + Math.min(n, offset + visible) + "/" + n + " \u2195");
            }
            out.add(new Shown(j, header.section(), title, true));
            for (int k = offset; k < Math.min(n, offset + visible); k++) {
                out.add(new Shown(body.get(k), header.section(), lines.get(body.get(k)).text(), false));
            }
        }
        shown = out;
    }

    /** The wheel over a list scrolls it. */
    @Override
    public void scroll(double delta) {
        if (hoveredSlotControl >= 0 && hoveredSlotControl < slotControls.size() && rack != null && panelFor >= 0 && delta != 0
                && rack.scrollControl(panelFor, slotControls.get(hoveredSlotControl).control().id(), delta)) {
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.2f, delta > 0 ? 1.4f : 1.0f);
            return;
        }
        if (hoveredSection >= 0 && delta != 0) {
            lineScroll.merge(hoveredSection, delta > 0 ? -1 : 1, Integer::sum);
            buildShown();
            return;
        }
        if (pages > 1 && delta != 0 && panel == null) {
            turnTo(page + (delta > 0 ? -1 : 1));
        }
    }

    /** The left end of line {@code j}, in the middle of its height: to the right of the panel's slots, top down. */
    private Vec3 linePoint(int j) {
        Vec3 topRight = panel.point(panel.cols() - 0.5, 0).add(panel.v().scale(panel.cellV() * 0.5));
        return topRight.add(panel.u().scale(0.04)).subtract(panel.v().scale(LINE_H * (j + 0.5)));
    }

    /** Where a slot's own button sits: one column to its right. */
    @Nullable
    private Vec3 slotControlPoint(UpgradeRack.SlotControl control) {
        return panel != null && panel.cells().containsKey(control.menuIndex())
                ? panel.cell(control.menuIndex()).add(panel.u().scale(panel.cellU())) : null;
    }

    private double choicePitch() {
        return panel == null ? 0.07 : Math.min(0.07, panel.cellU() * 0.75);
    }

    /**
     * Where an open upgrade's slots are laid: on a chest's open lid above the rack, standing just over the block otherwise
     * (over a shulker box, in front of its lifted lid).
     */
    private Surface panelSurface() {
        Vec3 up = new Vec3(0, 1, 0);
        return switch (style) {
            case BOX -> new Surface(new Vec3(base.x, base.y + 1.13, base.z).subtract(side().scale(7 / 16.0 - 0.005)), right(), up, side(),
                    partner == null ? 0.8 : 1.6, 0.36, false);
            case TOP -> new Surface(Vec3.atBottomCenterOf(pos).add(0, 1.36, 0).subtract(side().scale(0.47)), right(), up, side(), 0.8, 0.36, false);
            // on the top, towards its front edge: the buttons over the slots then fall in the top's middle, not past its far edge
            case FACE -> roofed
                    // its top is taken: upright in front of it, just over its top edge, clear of its slots and of what's on top
                    ? new Surface(base.add(0, 1.0, 0).add(side().scale(0.62)), right(), up, side(), partner == null ? 0.8 : 1.6, 0.3, false)
                    : new Surface(Vec3.atBottomCenterOf(pos).add(0, 1.004, 0).add(side().scale(0.2)), right(), forward(), up, 0.8, 0.5, true);
            case FLOAT -> new Surface(Vec3.atBottomCenterOf(pos).add(0, 1.17, 0).add(side().scale(0.53)), right(), up, side(), 0.8, 0.36, false);
        };
    }

    /** Which upgrade a menu index is (0..), or -1 for an ordinary slot. */
    private int upgradeAt(int index) {
        return rackSlots.indexOf(index);
    }

    /** Whether a menu slot is a filter slot (Sophisticated's), which holds a pattern rather than an item. */
    private boolean isFilterSlot(int index) {
        M menu = menu();
        return menu != null && ClientPlatform.INSTANCE.isFilterSlot(menu, index);
    }

    /** Whether the menu would let this stack into the slot. */
    private boolean mayPlace(int index, ItemStack stack) {
        M menu = menu();
        return menu != null && menu.getSlot(index).mayPlace(stack);
    }

    /** The slots whose window row is in [fromRow, toRow), laid on {@code at}. */
    private Grid grid(Surface at, int cols, int rows, List<Integer> own, int[] col, int[] row, int fromRow, int toRow) {
        double cellU = at.width() / cols;
        double cellV = Math.min(cellU * (flat() ? ROW_PITCH : UPRIGHT_ROW_PITCH), at.depth() / rows);
        // no wider than deep: few columns over a wide surface (a 12-wide window across a double chest) close up in the middle
        // instead of standing apart in stripes
        cellU = Math.min(cellU, cellV * 1.15);
        Map<Integer, int[]> cells = new HashMap<>();
        int[] lookup = new int[cols * rows];
        Arrays.fill(lookup, -1);
        for (int k = 0; k < own.size(); k++) {
            if (row[k] < fromRow || row[k] >= toRow) continue;
            int r = row[k] - fromRow;
            cells.put(own.get(k), new int[]{col[k], r});
            lookup[r * cols + col[k]] = own.get(k);
        }
        return new Grid(at, cols, rows, cellU, cellV, cells, lookup);
    }

    @Nullable
    private Grid gridFor(int slot) {
        if (panel != null && panel.cells().containsKey(slot)) return panel;
        for (Grid grid : grids) {
            if (grid.cells().containsKey(slot)) return grid;
        }
        return null;
    }

    /** Edge of a slot's square, half its side: as wide as the slot, whatever the row depth. */
    private static double half(Grid grid) {
        return Math.min(grid.cellU(), grid.cellV()) * 0.5;
    }

    // ---- staging -------------------------------------------------------------------------------------

    @Override
    public Vec3 center() {
        return work;
    }

    @Override
    public boolean workOnTop() {
        return flat();
    }

    /**
     * Storage above the eyes (the top of a three-high stack) is looked at level, from in front of it: the base mod otherwise keeps
     * the camera near the eyes (as its beacon doesn't), which would look up at it from below with the arms stretched up to it.
     */
    @Override
    public boolean freeCamera() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && workPoint().y - player.getEyeY() > 0.3;
    }

    /** How high over the feet a storage worked from its front may be: the top of a stack three blocks high, as players build them. */
    private static final double FRONT_REACH_UP = 2.65;

    /**
     * Storage worked from its front (cabinets, drawers, a roofed chest) is reached up to the top of a three-high stack, as the
     * window is; work on top keeps the game's usual limit, as nobody looks into a chest over their head.
     */
    @Override
    public boolean workable(Vec3 feet) {
        if (workOnTop() || super.workable(feet)) {
            return super.workable(feet);
        }
        Vec3 work = workPoint();
        double up = work.y - feet.y;
        return up >= -0.6 && up <= FRONT_REACH_UP && Math.hypot(work.x - feet.x, work.z - feet.z) <= 1.5;
    }

    /**
     * Inside a chest the work is hidden by the chest's own lid until it opens: the points that must be in view are kept within
     * the block that was used, which the reach check lets through.
     */
    @Override
    public List<Vec3> workSamples() {
        if (style != Style.BOX) {
            return super.workSamples();
        }
        Surface own = surfaces.get(0);
        for (Surface surface : surfaces) {
            if (Math.abs(surface.center().x - (pos.getX() + 0.5)) < 0.5 && Math.abs(surface.center().z - (pos.getZ() + 0.5)) < 0.5) own = surface;
        }
        Vec3 c = own.center().add(0, 0.04, 0), a = right().scale(0.2), b = side().scale(0.2);
        return List.of(c, c.add(a), c.subtract(a), c.add(b), c.subtract(b));
    }

    @Override
    public boolean worksAtAnAngle() {
        return style != Style.FLOAT;
    }

    @Override
    public boolean crouches() {
        return style == Style.FACE || style == Style.FLOAT;
    }

    /** How far in front of a face of its own the camera stands. */
    private static final double STACK_BACK = 1.2;

    @Override
    public double leanFov() {
        // a chest's slots are small: lean in closer than for a block-sized surface
        if (style == Style.BOX) return partner != null ? 58 : 48;
        // a double chest's front is wide: a wider view, as the camera can't go further back than the player stands
        if (chestFrontStyle() && partner != null) return 60;
        return style == Style.FACE && !chestFrontStyle() ? 62 : 56;
    }

    @Override
    public float bodyPitch() {
        return flat() ? 50f : 15f;
    }

    @Override
    public List<Vec3> approach(LocalPlayer player) {
        // the camera stays near the player (the base mod tethers it), so for a double chest's front the player stands further back
        double out = chestFrontStyle() && partner != null ? 1.1 : style == Style.FACE && !chestFrontStyle() ? 1.25 : 0.9;
        Vec3 stand = new Vec3(base.x + side.getStepX() * out, player.getY(), base.z + side.getStepZ() * out);
        double off = Math.hypot(stand.x - player.getX(), stand.z - player.getZ());
        // close by and able to work it from where they stand (moving over to the storage above or below, most often): no step.
        // A step makes the base mod start the camera over from the player's own eyes, a flicker when moving over between scenes
        boolean near = off <= 0.75 && workable(player.position()) && inFront(player.position());
        return off > 0.06 && !near ? List.of(stand) : List.of();
    }

    @Override
    public CameraRig.Pose lean() {
        Vec3 eye, look;
        switch (style) {
            case BOX -> {
                eye = partner == null ? work.add(side().scale(0.7)).add(0, 0.95, 0) : work.add(side().scale(0.95)).add(0, 1.2, 0);
                look = work.subtract(side().scale(0.04));
            }
            case TOP -> {
                eye = work.add(side().scale(0.62)).add(0, 0.6, 0);
                look = work.subtract(side().scale(0.04));
            }
            case FACE -> {
                // a chest's front is wider than a barrel's face (a double chest's twice as wide): further back to take it all in
                // a face of its own (a cabinet, a barrel on its side) far enough back that a strip of the blocks above and below it is
                // in view too: stacked storage is moved over to by pointing at it
                double back = !chestFrontStyle() ? STACK_BACK : partner == null ? 0.9 : 1.05;
                eye = work.add(side().scale(back)).add(0, 0.12, 0);
                // aimed a little above the middle, so the slots sit a little low on screen, clear of the drawer
                look = work.add(0, 0.05, 0);
            }
            default -> {
                // crouched in front of the opening, a little above it
                eye = work.add(side().scale(0.75)).add(0, 0.14, 0);
                look = work;
            }
        }
        if (panelView > 0.001 && style == Style.FACE && !roofed) {
            // standing up over the block: its top (the open upgrade) and its front (the storage) both in view
            double k = Anim.smoother(panelView);
            Vec3 openEye = work.add(side().scale(0.55)).add(0, 0.95, 0);
            Vec3 openLook = panelSurface().center().add(work).scale(0.5);
            eye = Anim.lerp(eye, openEye, k);
            look = Anim.lerp(look, openLook, k);
        } else if (panelView > 0.001) {
            // half way towards the open upgrade's slots and back a little, the same way round: both in view
            Vec3 toPanel = panelSurface().center().subtract(work).scale(0.5 * Anim.smoother(panelView));
            // a covered barrel's camera starts close to its face and backs off to take in the panel too; a covered chest's is back already
            Vec3 back = side().scale((chestFrontStyle() ? 0.05 : roofed ? 0.5 : 0.18) * Anim.smoother(panelView));
            eye = eye.add(toPanel).add(back);
            look = look.add(toPanel);
        }
        Vec3 dir = look.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(dir.y, Math.hypot(dir.x, dir.z)));
        return new CameraRig.Pose(eye, yaw, pitch, 0);
    }

    @Override
    public Vec3 rest(boolean rightHand) {
        double sign = rightHand ? 1 : -1;
        return switch (style) {
            // on the front rim of the chest
            case BOX -> base.add(side().scale(0.44)).add(0, 0.66, 0).add(right().scale(sign * (partner == null ? 0.26 : 0.5)));
            case TOP -> work.add(side().scale(0.38)).add(right().scale(sign * 0.26)).add(0, 0.06, 0);
            case FACE -> work.add(side().scale(0.18)).add(right().scale(sign * 0.38)).add(0, -0.28, 0);
            // on the box's front, either side below the opening
            case FLOAT -> work.add(side().scale(0.16)).add(right().scale(sign * 0.4)).add(0, -0.22, 0);
        };
    }

    @Override
    public BlockPos lightPos() {
        return style == Style.FACE ? pos.relative(side) : pos.above();
    }

    @Override
    public SoundEvent touchSound() {
        return shape == Storage.ENDER_CHEST || shape == Storage.SHULKER_BOX ? SoundEvents.STONE_STEP : SoundEvents.WOOD_STEP;
    }

    // ---- cursor and hands ----------------------------------------------------------------------------

    @Override
    public void updateCursor(boolean overPanel) {
        clearCursor();
        if (overPanel || menu() == null) {
            return;
        }
        layout();
        updatePanel();
        if (panel != null && !controls.isEmpty()) {
            Vec3 hit = Picking.cursorOnPlane(panel.at().center(), panel.normal());
            double half = controlPitch() * 0.45;
            for (int k = 0; hit != null && k < controls.size(); k++) {
                Vec3 rel = hit.subtract(controlPoint(k));
                if (Math.abs(rel.dot(panel.u())) <= half && Math.abs(rel.dot(panel.v())) <= half) {
                    hoveredControl = k;
                    aim = controlPoint(k);
                    return;
                }
            }
        }
        if (panel != null && !slotControls.isEmpty()) {
            Vec3 hit = Picking.cursorOnPlane(panel.at().center(), panel.normal());
            double half = panel.cellU() * 0.42;
            for (int k = 0; hit != null && k < slotControls.size(); k++) {
                Vec3 at = slotControlPoint(slotControls.get(k));
                if (at == null) continue;
                Vec3 rel = hit.subtract(at);
                if (Math.abs(rel.dot(panel.u())) <= half && Math.abs(rel.dot(panel.v())) <= half) {
                    hoveredSlotControl = k;
                    aim = at;
                    return;
                }
            }
        }
        hoveredSection = -1;
        if (panel != null && !shown.isEmpty()) {
            Vec3 hit = Picking.cursorOnPlane(panel.at().center(), panel.normal());
            for (int j = 0; hit != null && j < shown.size(); j++) {
                Vec3 rel = hit.subtract(linePoint(j));
                double along = rel.dot(panel.u()), across = rel.dot(panel.v());
                if (along < -0.02 || along > LINE_W || Math.abs(across) > LINE_H / 2) continue;
                hoveredSection = shown.get(j).section();
                if (!shown.get(j).header() && lines.get(shown.get(j).line()).clickable()) {
                    hoveredLine = shown.get(j).line();
                    aim = linePoint(j).add(panel.u().scale(0.05));
                    return;
                }
            }
        }
        if (panel != null && !choices.isEmpty()) {
            Vec3 hit = Picking.cursorOnPlane(panel.at().center(), panel.normal());
            double half = choicePitch() * 0.5;
            for (int k = 0; hit != null && k < choices.size(); k++) {
                Vec3 rel = hit.subtract(choicePoint(k));
                if (Math.abs(rel.dot(panel.u())) <= half && Math.abs(rel.dot(panel.v())) <= half) {
                    hoveredChoice = k;
                    aim = choicePoint(k);
                    return;
                }
            }
        }
        if (rackGrid != null && !rackButtons.isEmpty()) {
            Vec3 hit = Picking.cursorOnPlane(rackGrid.at().center(), rackGrid.normal());
            double half = rackGrid.cellU() * 0.45;
            for (int k = 0; hit != null && k < rackButtons.size(); k++) {
                Vec3 at = rackButtonPoint(k);
                Vec3 rel = hit.subtract(at);
                if (Math.abs(rel.dot(rackGrid.u())) <= half && Math.abs(rel.dot(rackGrid.v())) <= half) {
                    hoveredRackButton = k;
                    aim = at;
                    return;
                }
            }
        }
        for (int which = 0; pages > 1 && which < 2; which++) {
            Grid grid = pageArrowGrid(which);
            Vec3 at = pageArrowPoint(which);
            if (grid == null || at == null) continue;
            Vec3 hit = Picking.cursorOnPlane(grid.at().center(), grid.normal());
            double half = pageArrowHalf(grid) * 1.2;
            if (hit != null && Math.abs(hit.subtract(at).dot(grid.at().u())) <= half && Math.abs(hit.subtract(at).dot(grid.at().v())) <= half * 2) {
                hoveredPage = which;
                aim = at;
                return;
            }
        }
        List<Grid> under = new ArrayList<>(grids.size() + 1);
        if (panel != null) under.add(panel);
        under.addAll(grids);
        for (Grid grid : under) {
            Vec3 hit = Picking.cursorOnPlane(grid.at().center(), grid.normal());
            if (hit == null) continue;
            int slot = grid.pick(hit);
            if (slot >= 0) {
                hovered = slot;
                aim = grid.cell(slot);
                return;
            }
        }
    }

    @Override
    public void clearCursor() {
        super.clearCursor();
        hovered = -1;
        hoveredChoice = -1;
        hoveredControl = -1;
        hoveredLine = -1;
        hoveredSlotControl = -1;
        hoveredRackButton = -1;
        hoveredPage = -1;
    }

    /** Where the storage's own button {@code k} sits: after the upgrades in the rack's row, one slot's gap between. */
    private Vec3 rackButtonPoint(int k) {
        return rackGrid.point(rackGrid.cols() - rackButtonCount + k, 0);
    }

    @Override
    public Vec3 handTarget(Vec3 aim, Vec3 shoulder, boolean carrying, double tap) {
        Surface at = hoveredSurface();
        if (!at.lying()) {
            return aim.add(at.normal().scale(0.1 - 0.05 * tap)).add(0, -0.04, 0);
        }
        Vec3 reach = new Vec3(aim.x - shoulder.x, 0, aim.z - shoulder.z).normalize();
        double hover = carrying ? 0.075 : 0.045;
        return aim.add(0, HAND_Y + hover - 0.06 * tap, 0).subtract(reach.scale(ITEM_REACH));
    }

    @Override
    public Vec3 heldItemPoint(Vec3 hand, Vec3 shoulder) {
        Surface at = hoveredSurface();
        if (!at.lying()) {
            return hand.subtract(at.normal().scale(0.06)).add(0, 0.03, 0);
        }
        Vec3 reach = new Vec3(hand.x - shoulder.x, 0, hand.z - shoulder.z).normalize();
        return hand.add(reach.scale(ITEM_REACH)).add(0, -HAND_Y + 0.012, 0);
    }

    /** Once a frame: the camera draws back while an upgrade's slots are open, and comes in again after. */
    @Override
    public void beforeFrame() {
        panelView = Anim.approach(panelView, panel != null ? 1 : 0, 5, Math.min(0.1, Scene.frameDt));
    }

    /** The surface of the slot under the cursor (the main one when none is). */
    private Surface hoveredSurface() {
        if ((hoveredChoice >= 0 || hoveredControl >= 0 || hoveredLine >= 0 || hoveredSlotControl >= 0) && panel != null) return panel.at();
        if (hoveredRackButton >= 0 && rackGrid != null) return rackGrid.at();
        if (hoveredPage >= 0 && pageArrowGrid(hoveredPage) != null) return pageArrowGrid(hoveredPage).at();
        Grid grid = hovered >= 0 ? gridFor(hovered) : null;
        return grid != null ? grid.at() : surfaces.get(0);
    }

    // ---- actions -------------------------------------------------------------------------------------

    /** Left click takes or puts down the whole stack, right click half or one, shift-click sends it to the other side. */
    @Override
    protected void act(int button, boolean shift) {
        if (hoveredPage >= 0) {
            turnTo(page + (hoveredPage == 0 ? -1 : 1));
            return;
        }
        if (hoveredRackButton >= 0 && hoveredRackButton < rackButtons.size() && rack != null) {
            rack.pressRack(rackButtons.get(hoveredRackButton).id());
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.1f);
            return;
        }
        if (hoveredSlotControl >= 0 && hoveredSlotControl < slotControls.size() && rack != null && panelFor >= 0) {
            rack.press(panelFor, slotControls.get(hoveredSlotControl).control().id());
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.2f);
            return;
        }
        if (hoveredLine >= 0 && hoveredLine < lines.size() && rack != null && panelFor >= 0) {
            rack.pressLine(panelFor, lines.get(hoveredLine).id());
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.3f, 1.3f);
            return;
        }
        if (hoveredControl >= 0 && hoveredControl < controls.size() && rack != null && panelFor >= 0) {
            rack.press(panelFor, controls.get(hoveredControl).id());
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35f, 1.1f);
            return;
        }
        if (hoveredChoice >= 0 && rack != null && panelFor >= 0) {
            // the shape to cut, as a stonecutter's button
            rack.choose(panelFor, hoveredChoice);
            sound(SoundEvents.UI_STONECUTTER_SELECT_RECIPE, 0.6f, 1f);
            return;
        }
        int tank = hovered < 0 ? tankUnderCursor() : -1;
        if (tank >= 0) {
            // a fluid container on the cursor pours into the tank, or an empty one is filled from it (the server does it)
            M menu = menu();
            if (menu == null) return;
            if (carried().isEmpty()) {
                notice(Component.translatable("cinematicchests.tank.hold"));
                deny();
                return;
            }
            net.minecraft.core.Direction from = tanks.get(tank).from();
            com.cinematicchests.platform.ClientPlatform.INSTANCE.clickTank(menu.containerId, pos, from == null ? -1 : from.get3DDataValue());
            tanksReadAt = -1;
            return;
        }
        if (hovered < 0) {
            return;
        }
        boolean carrying = !carried().isEmpty();
        int upgrade = upgradeAt(hovered);
        if (upgrade >= 0 && rack != null) {
            if (carrying && !mayPlace(hovered, carried())) {
                notice(Component.translatable("cinematicchests.rack.not_upgrade"));
                deny();
                return;
            }
            if (!carrying && button == 0 && !shift && !slot(hovered).isEmpty()) {
                // opens its own slots over the block, as its tab does in the window; again closes them
                if (rack.upgradeSlots(upgrade).isEmpty()) {
                    notice(Component.translatable(rack.hasControls(upgrade) ? "cinematicchests.rack.no_panel" : "cinematicchests.rack.nothing"));
                    deny();
                } else {
                    boolean opening = rack.open() != upgrade;
                    rack.setOpen(opening ? upgrade : -1);
                    sound(opening ? SoundEvents.BUNDLE_DROP_CONTENTS : SoundEvents.BUNDLE_INSERT, 0.4f, opening ? 1.1f : 0.9f);
                }
                return;
            }
            if (!carrying && button == 1 && !shift && !slot(hovered).isEmpty()) {
                // right-click switches it on or off, as the switch beside it in the window
                if (rack.canSwitch(upgrade)) {
                    boolean on = !rack.enabled(upgrade);
                    rack.setEnabled(upgrade, on);
                    sound(SoundEvents.LEVER_CLICK, 0.4f, on ? 1.0f : 0.8f);
                } else {
                    notice(Component.translatable("cinematicchests.rack.always_on"));
                    deny();
                }
                return;
            }
        }
        if (panel != null && panel.cells().containsKey(hovered) && isFilterSlot(hovered)) {
            // a filter slot takes a pattern of the item in hand (the item stays in hand); an empty hand clears it
            ItemStack pattern = carrying ? carried().copyWithCount(1) : ItemStack.EMPTY;
            if (!carrying && slot(hovered).isEmpty()) {
                return;
            }
            M menu = menu();
            if (!ClientPlatform.INSTANCE.setFilterSlot(menu, hovered, pattern)) {
                return;
            }
            sound(SoundEvents.ITEM_FRAME_ADD_ITEM, 0.35f, carrying ? 1.2f : 0.9f);
            return;
        }
        if (!carrying && slot(hovered).isEmpty()) {
            return;
        }
        slotClick(hovered, button, shift);
        sound(carrying && !shift ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_REMOVE_ONE, 0.35f, 1.05f + (float) Math.random() * 0.15f);
    }

    /**
     * Whether this storage can be sorted from its scene: by its own mod (Sophisticated Storage), or else by Inventory Sorter or
     * Quark; either way only when there is a sort key.
     */
    private boolean canSort() {
        if (menu() == null || Sorting.key() == null) return false;
        return rack != null && rack.canSort() || !slots.isEmpty() && Sorting.modSorterReady();
    }

    /** Sorts the storage, as the sort key does over it in the window. */
    private boolean sortStorage() {
        M menu = menu();
        if (menu == null) return false;
        boolean sorted = false;
        if (rack != null && rack.canSort()) {
            rack.sort();
            sorted = true;
        } else if (!slots.isEmpty()) {
            // Inventory Sorter sorts the container the given slot belongs to (the one under the cursor, else the storage's first);
            // Quark sorts the open container
            int at = slots.contains(hovered) ? hovered : slots.get(0);
            sorted = Sorting.modSort(menu.getSlot(at));
        }
        if (sorted) {
            sound(SoundEvents.BUNDLE_DROP_CONTENTS, 0.35f, 1.2f);
        }
        return sorted;
    }

    /**
     * A mouse button other than left and right, pressed in the scene (the scene's screen hands only those two to {@link #act}):
     * the sort key, when it is bound to one. Left and right click always stay take and put.
     */
    public boolean extraButton(int button) {
        if (button <= 1 || moving() || !Sorting.isSortButton(button) || !canSort()) {
            return false;
        }
        return sortStorage();
    }

    /** The sort key sorts; the drop key over a slot throws one item from it (with Ctrl, the stack), as over a slot in the window. */
    @Override
    public boolean keyPressed(int key) {
        if (Search.isSearchKey(key) && menu() != null && !slots.isEmpty()) {
            openSearch();
            return true;
        }
        if (Sorting.isSortKey(key) && canSort()) {
            return sortStorage();
        }
        if (pages > 1 && (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_PAGEUP)) {
            turnTo(page - 1);
            return true;
        }
        if (pages > 1 && (key == InputConstants.KEY_RIGHT || key == InputConstants.KEY_PAGEDOWN)) {
            turnTo(page + 1);
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        M menu = menu();
        if (hovered < 0 || menu == null || mc.gameMode == null || mc.player == null || key != ClientPlatform.INSTANCE.boundKey(mc.options.keyDrop).getValue()
                || !carried().isEmpty() || slot(hovered).isEmpty()) {
            return false;
        }
        mc.gameMode.handleInventoryMouseClick(menu.containerId, hovered, ctrlDown() ? 1 : 0, ClickType.THROW, mc.player);
        return true;
    }

    /**
     * Opens the scene's text line for a search, holding the current one: what is typed dims the rest at once; Enter keeps the
     * search after the line closes, Esc clears it.
     */
    private void openSearch() {
        // the search (even the same one again) is followed to its page afresh
        pageFollowed = "";
        SceneScreen.edit(search, 50, text -> {
            search = text.trim();
            searchOpen = false;
            Search.closed();
        });
        searchOpen = SceneScreen.editing() != null;
        if (searchOpen) {
            Search.opened();
        }
    }

    /** What is searched for right now ("" for nothing): the open line's text as it is typed, else the kept search. */
    private String query() {
        if (searchOpen) {
            String typing = SceneScreen.editing();
            if (typing != null) {
                return typing.trim();
            }
            // closed without Enter: Esc, or the scene ending
            searchOpen = false;
            Search.closed();
            search = "";
        }
        return search;
    }

    /** Whether the item in slot {@code index} is searched for (always with no search, and for slots not of the storage). */
    private boolean matches(int index) {
        String query = query();
        if (query.isEmpty() || !slots.contains(index)) {
            return true;
        }
        if (!query.equals(matchQuery)) {
            matchQuery = query;
            matchCache.clear();
        }
        return matchCache.computeIfAbsent(index, i -> Search.matches(slot(i), query));
    }

    /** A line over the hotbar, as the game shows short notices. */
    private static void notice(Component text) {
        Minecraft.getInstance().gui.setOverlayMessage(text, false);
    }

    /** The mod's reason when it refused a change to the upgrades (a second upgrade of a kind, one another needs...). */
    @Override
    public void tick() {
        Component error = rack == null || menu() == null ? null : rack.error().orElse(null);
        if (error != null && !error.equals(lastRackError)) {
            notice(error.copy().withStyle(net.minecraft.ChatFormatting.RED));
        }
        lastRackError = error;
        matchCache.clear();
        followSearch();
        Search.frame();
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && aim != null) {
            mc.level.playLocalSound(aim.x, aim.y, aim.z, sound, SoundSource.PLAYERS, volume, pitch, false);
        }
    }

    @Override
    public void onEnd() {
        Search.closed();
        searchOpen = false;
        search = "";
        layout();
        Map<Integer, ItemStack> left = new LinkedHashMap<>();
        if (menu() != null) {
            for (int index : allSlots()) {
                left.put(index, slot(index).copy());
            }
        }
        leaving = left;
        super.onEnd();
    }

    @Override
    protected Vec3 restPoint(int slot) {
        Grid grid = gridFor(slot);
        return grid == null ? work : grid.cell(slot);
    }

    // ---- drawing -------------------------------------------------------------------------------------

    @Override
    public void renderScene(PoseStack pose, MultiBufferSource buffers, Camera camera, int light) {
        if (outro()) {
            // the lid closes over them: they sink back in and are gone
            double outro = Scene.time / Scene.OUTRO_LENGTH;
            float stay = (float) (1 - Anim.smoother(Anim.window(outro, 0.0, 0.45)));
            if (stay > 0.01f) {
                drawItems(pose, buffers, camera, leaving, stay, -1, light, false);
            }
            // a lid no longer asked open closes by itself (see Lids), however the scene ends
            return;
        }
        if (menu() == null) {
            return;
        }
        // the lid opens as the menu comes in
        openLid();
        layout();
        updatePanel();
        if (shownFor < 0 && (lid == null || lidOpen())) {
            // the contents come out as the menu comes in (once its lid is open, if it has one)
            shownFor = 0;
        } else if (shownFor >= 0) {
            shownFor += frameStep();
        }
        if (shownFor < 0) {
            return;
        }
        float appear = (float) Anim.smoother(Anim.clamp01(shownFor / 0.35));
        Map<Integer, ItemStack> items = new LinkedHashMap<>();
        for (int index : allSlots()) {
            items.put(index, slot(index));
        }
        drawItems(pose, buffers, camera, items, appear, hovered, light, true);
        if (panel != null && !choices.isEmpty()) {
            Vec3 cam = cameraPos(camera);
            for (int k = 0; k < choices.size(); k++) {
                ItemStack stack = choices.get(k);
                boolean block = ItemPlacer.isBlock(stack);
                float size = (float) (choicePitch() * (block ? 0.6 : 0.85) * (k == hoveredChoice ? 1.15 : 1)) * ItemFit.of(stack);
                ItemPlacer.drawOriented(pose, buffers, cam, stack, choicePoint(k).add(panel.normal().scale(block ? size / 2 : 0.006)),
                        ItemPlacer.lying(ItemPlacer.awayYaw(side), 90), size, light);
            }
        }
    }

    /**
     * Seconds the scene's animations move on this frame: the time since the last frame, however often the scene is drawn
     * in one, and at most a twentieth of a second, so a hitch (a chunk being rebuilt, the menu coming in) holds them back
     * rather than skipping them on.
     */
    private double frameStep() {
        double now = Scene.clock();
        if (now != stepAt) {
            step = stepAt < 0 ? 0 : Math.min(now - stepAt, 0.05);
            stepAt = now;
        }
        return step;
    }

    /** The lid is wanted open, this frame. */
    private void openLid() {
        //? if !fabric {
        // the block's lid as it is now: an upgrade put in mid-scene can change the block's state, and with it its lid
        var level = Minecraft.getInstance().level;
        if (level != null) lid = Lids.forState(level.getBlockState(pos));
        if (lid != null) Lids.open(pos, lid);
        //?}
    }

    /** Whether the lid is all the way open. */
    private boolean lidOpen() {
        //? if !fabric {
        return Lids.isOpen(pos);
        //?} else {
        /*return true;
        *///?}
    }

    /** The contents in their slots; {@code k} 0..1 how far they have come out (the scene opening or closing). */
    private void drawItems(PoseStack pose, MultiBufferSource buffers, Camera camera, Map<Integer, ItemStack> items, float k, int hover,
            int sceneLight, boolean searched) {
        Vec3 cam = cameraPos(camera);
        Vec3 inside = base.add(0, 0.5, 0);
        for (Map.Entry<Integer, ItemStack> entry : items.entrySet()) {
            int index = entry.getKey();
            ItemStack stack = entry.getValue();
            Grid grid = gridFor(index);
            if (stack.isEmpty() || grid == null) {
                continue;
            }
            Vec3 cell = grid.cell(index);
            Vec3 at = switch (style) {
                // a little over the slot squares, so flat items never sink into them
                case BOX, TOP -> cell.add(0, 0.004 - 0.12 * (1 - k), 0);
                case FACE -> cell.subtract(grid.normal().scale(0.06 * (1 - k)));
                case FLOAT -> Anim.lerp(inside, cell, k);
            };
            // what a search leaves out is drawn smaller and in the dark, as the window dims those slots
            boolean dim = searched && !matches(index);
            int light = dim ? LightTexture.pack(0, 0) : sceneLight;
            // a model bigger than a block (some mods' furniture) is shrunk to fit its slot like any other item
            float grow = k * (index == hover ? 1.15f : 1f) * (dim ? 0.7f : 1f) * ItemFit.of(stack);
            double side2 = half(grid) * 2;
            boolean block = ItemPlacer.isBlock(stack);
            if (grid.at().lying()) {
                // a stack is drawn as a small, untidy pile, which spreads wider than one item: smaller, to stay in its square
                float scale = (float) (side2 * (stack.getCount() > 1 ? 0.84 : 1.05) / ItemPlacer.FLAT_SIZE) * grow;
                ItemPlacer.render(pose, buffers, cam, stack, at, frontOf(stack, side), 977L + index * 31L, scale, FLAT_TILT, light);
            } else {
                float size = (float) (side2 * (block ? 0.7 : 0.95)) * grow;
                ItemPlacer.drawOriented(pose, buffers, cam, stack, at.add(grid.normal().scale(block ? size / 2 : 0.006)),
                        ItemPlacer.lying(ItemPlacer.awayYaw(frontOf(stack, side)), 90), size, light);
            }
        }
    }

    /**
     * Stack sizes, drawn on the screen like the numbers in the window's slots: at the bottom right of each item, white with a
     * shadow, sized to the slot as it appears. Drawn in the world they were hidden behind the items' own blocks.
     */
    @Override
    public void renderScreen(GuiGraphics graphics, Font font, float alpha) {
        if (outro() || menu() == null || shownFor < 0.35) {
            return;
        }
        int color = (int) Math.round(Anim.clamp01(alpha) * 255) << 24 | 0xFFFFFF;
        for (int j = 0; panel != null && j < shown.size(); j++) {
            Shown line = shown.get(j);
            Vec3 left = linePoint(j).add(panel.normal().scale(0.01));
            double[] at = Picking.toGui(left);
            double[] below = Picking.toGui(left.subtract(panel.v().scale(LINE_H)));
            if (at == null || below == null) continue;
            float scale = (float) Math.max(0.4, Math.min(1.2, Math.hypot(below[0] - at[0], below[1] - at[1]) / 10.0));
            boolean clickable = !line.header() && lines.get(line.line()).clickable();
            int rgb = line.header() ? 0xB8A27A : !clickable ? 0x9A9A9A : line.line() == hoveredLine ? 0xFFF080 : 0xFFFFFF;
            pushLabel(graphics, at[0], at[1], scale);
            graphics.drawString(font, line.text(), 0, -font.lineHeight / 2, (color & 0xFF000000) | rgb, true);
            popLabel(graphics);
        }
        List<UpgradeRack.Caption> captions = panel != null && rack != null && panelFor >= 0 ? rack.captions(panelFor) : List.of();
        for (UpgradeRack.Caption caption : captions) {
            // what the upgrade's slots are for, in the panel's own lettering colour, sized to its cells
            Vec3 middle = panel.point(caption.col(), caption.row()).add(panel.normal().scale(0.01));
            double[] at = Picking.toGui(middle);
            double[] edge = Picking.toGui(middle.add(panel.u().scale(panel.cellU() * 0.5)));
            if (at == null || edge == null) continue;
            float scale = (float) Math.max(0.4, Math.min(1.2, Math.hypot(edge[0] - at[0], edge[1] - at[1]) * 2 / 22.0));
            pushLabel(graphics, at[0], at[1], scale);
            graphics.drawString(font, caption.text(), -font.width(caption.text()) / 2, -font.lineHeight / 2 + 1,
                    (color & 0xFF000000) | 0xB8A27A, true);
            popLabel(graphics);
        }
        for (int k = 0; panel != null && k < slotControls.size(); k++) {
            Vec3 point = slotControlPoint(slotControls.get(k));
            if (point == null) continue;
            UpgradeRack.Control control = slotControls.get(k).control();
            double[] at = Picking.toGui(point.add(panel.normal().scale(0.01)));
            double[] edge = Picking.toGui(point.add(panel.u().scale(panel.cellU() * 0.4)));
            if (at == null || edge == null) continue;
            float scale = (float) Math.max(0.5, Math.min(1.4, (edge[0] - at[0]) * 2 / 14.0));
            pushLabel(graphics, at[0], at[1], scale);
            int glyphColor = control.lit() ? (color & 0xFF000000) | 0xA8F070 : color;
            graphics.drawString(font, control.glyph(), -font.width(control.glyph()) / 2, -font.lineHeight / 2 + 1, glyphColor, true);
            popLabel(graphics);
        }
        for (int k = 0; panel != null && k < controls.size(); k++) {
            UpgradeRack.Control control = controls.get(k);
            if (control.group() == null || (k > 0 && control.group().equals(controls.get(k - 1).group()))) continue;
            Vec3 start = controlPoint(k).subtract(panel.u().scale(controlPitch() * 0.6)).add(panel.normal().scale(0.01));
            double[] at = Picking.toGui(start);
            double[] below = Picking.toGui(start.subtract(panel.v().scale(LINE_H)));
            if (at == null || below == null) continue;
            float scale = (float) Math.max(0.4, Math.min(1.2, Math.hypot(below[0] - at[0], below[1] - at[1]) / 10.0));
            pushLabel(graphics, at[0], at[1], scale);
            graphics.drawString(font, control.group(), -font.width(control.group()), -font.lineHeight / 2, (color & 0xFF000000) | 0xB8A27A, true);
            popLabel(graphics);
        }
        for (int k = 0; panel != null && k < controls.size(); k++) {
            UpgradeRack.Control control = controls.get(k);
            Vec3 middle = controlPoint(k).add(panel.normal().scale(0.01));
            double[] at = Picking.toGui(middle);
            double[] edge = Picking.toGui(middle.add(panel.u().scale(controlPitch() * 0.45)));
            if (at == null || edge == null) continue;
            float scale = (float) Math.max(0.5, Math.min(1.4, (edge[0] - at[0]) * 2 / 14.0));
            pushLabel(graphics, at[0], at[1], scale);
            int glyphColor = control.lit() ? (color & 0xFF000000) | 0xA8F070 : color;
            graphics.drawString(font, control.glyph(), -font.width(control.glyph()) / 2, -font.lineHeight / 2 + 1, glyphColor, true);
            popLabel(graphics);
        }
        for (int which = 0; pages > 1 && which < 2; which++) {
            Grid grid = pageArrowGrid(which);
            Vec3 point = pageArrowPoint(which);
            if (grid == null || point == null) continue;
            Vec3 middle = point.add(grid.normal().scale(0.01));
            double[] at = Picking.toGui(middle);
            double[] edge = Picking.toGui(middle.add(grid.at().u().scale(pageArrowHalf(grid))));
            if (at == null || edge == null) continue;
            float scale = (float) Math.max(0.5, Math.min(1.4, Math.abs(edge[0] - at[0]) * 2 / 9.0));
            boolean can = which == 0 ? page > 0 : page < pages - 1;
            // green when what is searched for lies that way
            int glyphColor = !can ? (color & 0xFF000000) | 0x6A6058 : matchesThatWay(which == 0 ? -1 : 1) ? (color & 0xFF000000) | 0xA8F070 : color;
            String glyph = which == 0 ? "<" : ">";
            pushLabel(graphics, at[0], at[1], scale);
            graphics.drawString(font, glyph, -font.width(glyph) / 2, -font.lineHeight / 2 + 1, glyphColor, true);
            popLabel(graphics);
            if (which == 1) {
                // the page, under the arrow that turns on
                double[] below = Picking.toGui(middle.subtract(grid.at().v().scale(pageArrowHalf(grid) * 2.6)));
                if (below != null) {
                    String text = (page + 1) + "/" + pages;
                    pushLabel(graphics, below[0], below[1], scale * 0.75f);
                    graphics.drawString(font, text, -font.width(text) / 2, -font.lineHeight / 2 + 1, color, true);
                    popLabel(graphics);
                }
            }
        }
        for (int k = 0; rackGrid != null && k < rackButtons.size(); k++) {
            UpgradeRack.Control control = rackButtons.get(k);
            Vec3 middle = rackButtonPoint(k).add(rackGrid.normal().scale(0.01));
            double[] at = Picking.toGui(middle);
            double[] edge = Picking.toGui(middle.add(rackGrid.u().scale(rackGrid.cellU() * 0.45)));
            if (at == null || edge == null) continue;
            float scale = (float) Math.max(0.5, Math.min(1.4, (edge[0] - at[0]) * 2 / 14.0));
            pushLabel(graphics, at[0], at[1], scale);
            graphics.drawString(font, control.glyph(), -font.width(control.glyph()) / 2, -font.lineHeight / 2 + 1, color, true);
            popLabel(graphics);
        }
        for (int index : ChestConfig.showCounts() ? allSlots() : List.<Integer>of()) {
            ItemStack stack = slot(index);
            Grid grid = gridFor(index);
            if (stack.getCount() <= 1 || grid == null) {
                continue;
            }
            double half = half(grid);
            Vec3 cell = grid.cell(index).add(grid.normal().scale(grid.at().lying() ? 0.02 : 0.01));
            double[] corner = Picking.toGui(cell.add(grid.u().scale(half)).subtract(grid.v().scale(half)));
            double[] left = Picking.toGui(cell.subtract(grid.u().scale(half)).subtract(grid.v().scale(half)));
            if (corner == null || left == null) {
                continue;
            }
            // a window slot is 16 px across with a 9 px number: keep that proportion, within reason
            float scale = (float) Math.max(0.5, Math.min(1.0, (corner[0] - left[0]) / 16.0));
            String text = String.valueOf(stack.getCount());
            int shade = matches(index) ? color : (int) ((color >>> 24) * 0.4f) << 24 | 0x707070;
            pushLabel(graphics, corner[0], corner[1], scale);
            graphics.drawString(font, text, -font.width(text), -font.lineHeight + 1, shade, true);
            popLabel(graphics);
        }
        drawSearch(graphics, font, alpha);
    }

    /**
     * How many of the storage's slots hold what is searched for: beside the search line while it is open, else with the search
     * itself in its place, so a search that stays is never forgotten.
     */
    private void drawSearch(GuiGraphics graphics, Font font, float alpha) {
        String query = query();
        if (query.isEmpty()) {
            return;
        }
        int found = 0;
        for (int index : slots) {
            if (!slot(index).isEmpty() && matches(index)) found++;
        }
        int width = graphics.guiWidth(), y = graphics.guiHeight() - 52;
        int a = (int) Math.round(Anim.clamp01(alpha) * 255) << 24;
        Component count = Component.translatable("cinematicchests.search.found", found);
        int rgb = found == 0 ? 0xFF8080 : 0xFFE07A;
        if (SceneScreen.editing() != null) {
            // the line is 170 wide, centred, with an 8 px margin
            graphics.drawString(font, count, (width + 170) / 2 + 14, y + 2, a | rgb, true);
        } else {
            Component line = Component.translatable("cinematicchests.search.kept", query, count, Search.keyName() == null ? "" : Search.keyName());
            graphics.drawString(font, line, (width - font.width(line)) / 2, y + 2, a | rgb, true);
        }
    }

    /**
     * Working: every slot drawn as a square like the window's, the one under the cursor filled warm, or red when the carried
     * stack won't go there.
     */
    @Override
    public void renderWorld(PoseStack pose, MultiBufferSource buffers, Vec3 camera, int light) {
        if (menu() == null || shownFor < 0) {
            // a lidded block's slots come once its lid is open
            return;
        }
        layout();
        boolean showGrid = ChestConfig.showGrid();
        ItemStack carried = carried();
        //? if >=1.21.11 {
        /*VertexConsumer quads = buffers.getBuffer(slotQuads());
        *///?} else {
        VertexConsumer quads = buffers.getBuffer(RenderType.debugQuads());
        //?}
        for (int index : allSlots()) {
            Grid g = gridFor(index);
            boolean hover = index == hovered;
            if (g == null || !hover && !showGrid) {
                continue;
            }
            ItemStack there = slot(index);
            boolean ok = carried.isEmpty() || (there.isEmpty() ? mayPlace(index, carried) : ItemStack.isSameItemSameComponents(carried, there));
            int upgrade = upgradeAt(index);
            // a switched-off upgrade sits in a red slot
            boolean off = upgrade >= 0 && rack != null && !there.isEmpty() && !rack.enabled(upgrade);
            Vec3 at = g.cell(index).add(g.normal().scale(0.001)).subtract(camera);
            // a square the size of the item, with a small gap to its neighbours as between the window's slots; a chest's rows
            // can be deeper than its slots are wide, and the rest of the row's depth stays bare floor
            double half = half(g) * 0.9;
            Vec3 u = g.u().scale(half), v = g.v().scale(half);
            int fill, frame;
            if (style == Style.BOX || chestFrontStyle()) {
                // A chest is drawn after the scene: whatever a see-through square lets through is what lay behind the chest
                // (the ground), not its floor. So inside chests the squares are solid, in the colours of the chest's wood.
                float pulse = (float) (0.5 + 0.5 * Math.sin(Scene.clock() * 5));
                fill = !hover ? (off ? 0xFF4A1E1A : 0xFF2E241A) : ok ? lerpColor(0xFF6B5432, 0xFF7F6640, pulse) : 0xFF6A2620;
                frame = hover ? 0xFFF2E6C8 : 0xFF9C8460;
            } else if (hover) {
                int a = (int) (110 + 30 * Math.sin(Scene.clock() * 5));
                fill = ok ? a << 24 | 0xFFE6A0 : a << 24 | 0xFF4030;
                frame = 0xE0FFFFFF;
            } else {
                fill = off ? 0x70A02020 : 0x50000000;
                frame = 0x70FFFFFF;
            }
            quad(quads, pose, at, u, v, fill);
            double t = half * 0.16;
            Vec3 lift = g.normal().scale(0.0005);
            Vec3 un = g.u().scale(t), vn = g.v().scale(t);
            // the frame: four thin strips along the edges
            quad(quads, pose, at.add(v).subtract(vn.scale(0.5)).add(lift), u, vn.scale(0.5), frame);
            quad(quads, pose, at.subtract(v).add(vn.scale(0.5)).add(lift), u, vn.scale(0.5), frame);
            quad(quads, pose, at.add(u).subtract(un.scale(0.5)).add(lift), un.scale(0.5), v, frame);
            quad(quads, pose, at.subtract(u).add(un.scale(0.5)).add(lift), un.scale(0.5), v, frame);
        }
        drawRackButtons(quads, pose, camera);
        drawPageArrows(quads, pose, camera);
        drawPanelExtras(quads, pose, camera);
        drawTanks(quads, pose, camera);
    }

    // ---- fluid tanks -------------------------------------------------------------------------------------

    /** Reads the block's tanks again, four times a second: they fill and empty while it is worked (a bucket, a pipe). */
    private void readTanks() {
        double now = Scene.clock();
        if (tanksReadAt >= 0 && now - tanksReadAt < 0.25 && now >= tanksReadAt) return;
        tanksReadAt = now;
        var level = Minecraft.getInstance().level;
        // with an upgrade rack, its tanks show on their upgrade's panel instead
        boolean auto = com.cinematicchests.ContainerRule.AUTO_TANKS.equals(tankSides);
        tanks = level == null || tankSides.isEmpty() || auto && rack != null ? List.of() : Tanks.read(level, pos, side, tankSides);
    }

    /**
     * Tank {@code k}'s gauge: its middle, and half its width (u) and height (v). The gauges stand beside the storage's slots, on
     * the side of the block they were read from (beyond the page arrows), each further out than the one before.
     */
    @Nullable
    private Vec3[] tankSpot(int k) {
        if (k >= tanks.size()) return null;
        int sideOf = tanks.get(k).side();
        int before = 0;
        for (int i = 0; i < k; i++) if (tanks.get(i).side() == sideOf) before++;
        Grid grid = pageArrowGrid(sideOf < 0 ? 0 : 1);
        if (grid == null) return null;
        double sign = sideOf * Math.signum(grid.at().u().dot(right()) == 0 ? 1 : grid.at().u().dot(right()));
        double halfU = grid.cellU() * 0.2, gap = grid.cellU() * 0.18;
        double out = grid.at().width() / 2 + (pages > 1 ? grid.at().width() / (1 - 2 * PAGE_ARROW_ROOM) * PAGE_ARROW_ROOM : 0)
                + gap + halfU + before * (2 * halfU + gap);
        double halfV = Math.max(grid.rows() * grid.cellV() * 0.9, 0.14) / 2;
        Vec3 middle = grid.at().center().add(grid.at().u().scale(sign * out)).add(grid.normal().scale(0.001));
        return new Vec3[]{middle, grid.at().u().scale(halfU), grid.at().v().scale(halfV), grid.normal()};
    }

    private void drawTanks(VertexConsumer quads, PoseStack pose, Vec3 camera) {
        readTanks();
        for (int k = 0; k < tanks.size(); k++) {
            Vec3[] spot = tankSpot(k);
            if (spot == null) continue;
            Tanks.Tank tank = tanks.get(k).tank();
            drawGauge(quads, pose, spot[0].subtract(camera), spot[1], spot[2], spot[3], tank.fill(), tank.color());
        }
    }

    /** The tank under the cursor, or -1. */
    private int tankUnderCursor() {
        for (int k = 0; k < tanks.size(); k++) {
            Vec3[] spot = tankSpot(k);
            if (spot == null) continue;
            Vec3 hit = Picking.cursorOnPlane(spot[0], spot[3]);
            if (hit == null) continue;
            Vec3 rel = hit.subtract(spot[0]);
            if (Math.abs(rel.dot(spot[1].normalize())) <= spot[1].length() * 1.3 && Math.abs(rel.dot(spot[2].normalize())) <= spot[2].length()) {
                return k;
            }
        }
        return -1;
    }

    /**
     * A gauge drawn as a glass tank: a dark back, the fluid filled from the bottom (-v) to its level with a lighter surface, a
     * glint down one side, marks at each quarter, and a frame as the slots have. {@code c} is camera-relative.
     */
    private static void drawGauge(VertexConsumer quads, PoseStack pose, Vec3 c, Vec3 u, Vec3 v, Vec3 normal, float fill, int argb) {
        Vec3 lift = normal.scale(0.0004);
        quad(quads, pose, c, u, v, 0xFF1C1814);
        float f = Math.max(0f, Math.min(1f, fill));
        Vec3 at = c.add(lift);
        if (f > 0) {
            Vec3 level = v.scale(f);
            Vec3 middle = at.subtract(v).add(level);
            quad(quads, pose, middle, u, level, argb);
            // the surface: a lighter band at the top of the fluid
            double band = Math.min(f, 0.05);
            quad(quads, pose, at.subtract(v).add(v.scale(2 * f - band)).add(lift), u, v.scale(band), lerpColor(argb, 0xFFFFFFFF, 0.4f));
        }
        Vec3 top = at.add(lift.scale(2));
        // a glint down the left of the glass
        quad(quads, pose, top.subtract(u.scale(0.55)), u.scale(0.12), v.scale(0.94), 0x38FFFFFF);
        // marks at each quarter, on the right
        for (int q = 1; q < 4; q++) {
            quad(quads, pose, top.add(u.scale(0.6)).subtract(v).add(v.scale(q / 2.0)), u.scale(0.4), v.scale(0.012), 0x70FFFFFF);
        }
        // the frame: four strips along the edges, as thick both ways
        double t = u.length() * 0.14;
        Vec3 un = u.normalize().scale(t), vn = v.normalize().scale(t);
        quad(quads, pose, top.add(v), u.add(un), vn, 0xFF9C8460);
        quad(quads, pose, top.subtract(v), u.add(un), vn, 0xFF9C8460);
        quad(quads, pose, top.add(u), un, v, 0xFF9C8460);
        quad(quads, pose, top.subtract(u), un, v, 0xFF9C8460);
    }

    /** The page arrows, drawn like the rack's buttons; one that can't turn further is dimmer. */
    private void drawPageArrows(VertexConsumer quads, PoseStack pose, Vec3 camera) {
        for (int which = 0; pages > 1 && which < 2; which++) {
            Grid grid = pageArrowGrid(which);
            Vec3 point = pageArrowPoint(which);
            if (grid == null || point == null) continue;
            double h = pageArrowHalf(grid);
            Vec3 u = grid.at().u().scale(h), v = grid.at().v().scale(h * 2);
            Vec3 edge = grid.normal().scale(0.0005);
            Vec3 at = point.add(grid.normal().scale(0.001)).subtract(camera);
            boolean can = which == 0 ? page > 0 : page < pages - 1;
            quad(quads, pose, at, u, v, !can ? 0x802E241A : which == hoveredPage ? 0xFF8A7048 : 0xFF2E241A);
            quad(quads, pose, at.add(v.scale(0.95)).add(edge), u, v.scale(0.05), 0xFF9C8460);
            quad(quads, pose, at.subtract(v.scale(0.95)).add(edge), u, v.scale(0.05), 0xFF9C8460);
        }
    }

    /** The storage's own buttons at the end of the rack, drawn like an upgrade's buttons. */
    private void drawRackButtons(VertexConsumer quads, PoseStack pose, Vec3 camera) {
        if (rackGrid == null) return;
        double ch = rackGrid.cellU() * 0.42;
        Vec3 u = rackGrid.u().scale(ch), v = rackGrid.v().scale(ch);
        Vec3 edge = rackGrid.normal().scale(0.0005);
        for (int k = 0; k < rackButtons.size(); k++) {
            Vec3 at = rackButtonPoint(k).add(rackGrid.normal().scale(0.001)).subtract(camera);
            quad(quads, pose, at, u, v, k == hoveredRackButton ? 0xFF8A7048 : 0xFF2E241A);
            quad(quads, pose, at.add(v.scale(0.92)).add(edge), u, v.scale(0.08), 0xFF9C8460);
            quad(quads, pose, at.subtract(v.scale(0.92)).add(edge), u, v.scale(0.08), 0xFF9C8460);
        }
    }

    /** The open upgrade's gauges (a furnace's arrow and flame) and its choices' frames, the chosen one lit. */
    private void drawPanelExtras(VertexConsumer quads, PoseStack pose, Vec3 camera) {
        if (panel == null || rack == null || panelFor < 0) {
            return;
        }
        Vec3 lift = panel.normal().scale(0.0015);
        float[] gauges = rack.gauges(panelFor);
        if (gauges != null) {
            double cell = panel.cellU();
            // the arrow from the input towards the result, filling as it cooks; the flame a column before it
            int[] gauge = rack.gaugeAt(panelFor);
            double gc = gauge == null ? 1 : gauge[0], gr = gauge == null ? 1 : gauge[1];
            Vec3 arrow = panel.point(gc, gr).add(lift).subtract(camera);
            Vec3 du = panel.u().scale(cell * 0.4), dv = panel.v().scale(cell * 0.12);
            quad(quads, pose, arrow, du, dv, 0xFF3A3028);
            if (gauges[0] > 0) {
                Vec3 filled = arrow.subtract(du).add(du.scale(gauges[0])).add(lift);
                quad(quads, pose, filled, du.scale(gauges[0]), dv, 0xFFF2F2F2);
            }
            // the flame between input and fuel, shrinking as the fuel burns away
            Vec3 flame = panel.point(gc - 1, gr).add(lift).subtract(camera);
            Vec3 fu = panel.u().scale(cell * 0.14), fv = panel.v().scale(cell * 0.3);
            quad(quads, pose, flame, fu, fv, 0xFF3A3028);
            if (gauges[1] > 0) {
                Vec3 lit = flame.subtract(fv).add(fv.scale(gauges[1])).add(lift);
                quad(quads, pose, lit, fu, fv.scale(gauges[1]), 0xFFFF9A20);
            }
        }
        UpgradeRack.Meter meter = rack.meter(panelFor);
        if (meter != null) {
            Vec3 middle = meterPoint().add(lift).subtract(camera);
            double height = meterHeight();
            Vec3 mu = panel.u().scale(panel.cellU() * 0.18), mv = panel.v().scale(height / 2);
            drawGauge(quads, pose, middle, mu, mv, panel.normal(), meter.fill(), meter.argb());
        }
        double ch = controlPitch() * 0.44;
        for (int k = 0; k < controls.size(); k++) {
            UpgradeRack.Control control = controls.get(k);
            Vec3 at = controlPoint(k).add(panel.normal().scale(0.001)).subtract(camera);
            int fill = k == hoveredControl ? 0xFF8A7048 : control.lit() ? 0xFF4F6B2E : 0xFF2E241A;
            quad(quads, pose, at, panel.u().scale(ch), panel.v().scale(ch), fill);
            Vec3 edge = panel.normal().scale(0.0005);
            quad(quads, pose, at.add(panel.v().scale(ch * 0.92)).add(edge), panel.u().scale(ch), panel.v().scale(ch * 0.08), 0xFF9C8460);
            quad(quads, pose, at.subtract(panel.v().scale(ch * 0.92)).add(edge), panel.u().scale(ch), panel.v().scale(ch * 0.08), 0xFF9C8460);
        }
        double sh = panel.cellU() * 0.4;
        for (int k = 0; k < slotControls.size(); k++) {
            Vec3 point = slotControlPoint(slotControls.get(k));
            if (point == null) continue;
            Vec3 at = point.add(panel.normal().scale(0.001)).subtract(camera);
            boolean lit = slotControls.get(k).control().lit();
            quad(quads, pose, at, panel.u().scale(sh), panel.v().scale(sh),
                    k == hoveredSlotControl ? 0xFF8A7048 : lit ? 0xFF4F6B2E : 0xFF2E241A);
        }
        int active = rack.activeSlot(panelFor);
        if (active >= 0 && panel.cells().containsKey(active)) {
            double h = Math.min(panel.cellU(), panel.cellV()) * 0.5;
            Vec3 at = panel.cell(active).add(panel.normal().scale(0.0012)).subtract(camera);
            Vec3 u = panel.u().scale(h), v = panel.v().scale(h);
            Vec3 un = panel.u().scale(h * 0.12), vn = panel.v().scale(h * 0.12);
            int green = 0xFF5FD03A;
            quad(quads, pose, at.add(v).subtract(vn), u, vn, green);
            quad(quads, pose, at.subtract(v).add(vn), u, vn, green);
            quad(quads, pose, at.add(u).subtract(un), un, v, green);
            quad(quads, pose, at.subtract(u).add(un), un, v, green);
        }
        if (!choices.isEmpty()) {
            int chosen = rack.chosen(panelFor);
            double half = choicePitch() * 0.46;
            for (int k = 0; k < choices.size(); k++) {
                if (k != chosen && k != hoveredChoice) continue;
                Vec3 at = choicePoint(k).add(panel.normal().scale(0.001)).subtract(camera);
                quad(quads, pose, at, panel.u().scale(half), panel.v().scale(half), k == chosen ? 0xFF7F6640 : 0x80FFE6A0);
            }
        }
    }

    /** A tank's or battery's level stands beside the upgrade's slots, as tall as them. */
    private Vec3 meterPoint() {
        return panel.point(panel.cols() - 0.5 + 0.55, (panel.rows() - 1) / 2.0);
    }

    private double meterHeight() {
        return Math.max(panel.rows() * panel.cellV() * 0.9, 0.14);
    }

    /** Whether the cursor is on the meter, for its tooltip. */
    private boolean overMeter() {
        if (panel == null || rack == null || panelFor < 0 || rack.meter(panelFor) == null) return false;
        Vec3 hit = Picking.cursorOnPlane(panel.at().center(), panel.normal());
        if (hit == null) return false;
        Vec3 rel = hit.subtract(meterPoint());
        return Math.abs(rel.dot(panel.u())) <= panel.cellU() * 0.25 && Math.abs(rel.dot(panel.v())) <= meterHeight() / 2;
    }

    private static int lerpColor(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int ca = a >>> shift & 0xFF, cb = b >>> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * t) << shift;
        }
        return out;
    }

    /** A flat quad round {@code c} (camera-relative) spanning ±u, ±v, in one ARGB colour. */
    private static void quad(VertexConsumer vc, PoseStack pose, Vec3 c, Vec3 u, Vec3 v, int argb) {
        int a = argb >>> 24, r = argb >> 16 & 0xFF, g = argb >> 8 & 0xFF, b = argb & 0xFF;
        Vec3[] corners = {c.subtract(u).subtract(v), c.add(u).subtract(v), c.add(u).add(v), c.subtract(u).add(v)};
        for (Vec3 p : corners) {
            //? if forge {
            /*vc.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z).color(r, g, b, a).endVertex();
            *///?} else {
            vc.addVertex(pose.last(), (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
            //?}
        }
    }

    // ---- words ---------------------------------------------------------------------------------------

    @Nullable
    @Override
    public List<Component> tooltip(ItemStack carried) {
        if (hoveredRackButton >= 0 && hoveredRackButton < rackButtons.size()) {
            UpgradeRack.Control button = rackButtons.get(hoveredRackButton);
            Component how = "sort".equals(button.id())
                    ? Sorting.keyName() == null ? null : Component.translatable("cinematicchests.sort.key", Sorting.keyName())
                    : Component.translatable("cinematicchests.sort.cycle");
            return how == null ? List.of(button.name()) : List.of(button.name(), how.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (hoveredControl >= 0 && hoveredControl < controls.size()) {
            return List.of(controls.get(hoveredControl).name());
        }
        if (hoveredSlotControl >= 0 && hoveredSlotControl < slotControls.size()) {
            return List.of(slotControls.get(hoveredSlotControl).control().name(),
                    Component.translatable("cinematicchests.opt.click_condition").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (hoveredLine >= 0 && hoveredLine < lines.size() && lines.get(hoveredLine).hint() != null) {
            return List.of(lines.get(hoveredLine).hint().copy().withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (hovered < 0 && hoveredChoice < 0 && overMeter()) {
            return List.of(rack.meter(panelFor).amount());
        }
        if (hovered < 0) {
            int tank = tankUnderCursor();
            if (tank >= 0) return List.of(tanks.get(tank).tank().line(),
                    Component.translatable("cinematicchests.tank.click").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (hoveredChoice >= 0 && hoveredChoice < choices.size()) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), choices.get(hoveredChoice)));
            lines.add(Component.translatable("cinematicchests.panel.choose").withStyle(net.minecraft.ChatFormatting.GRAY));
            return lines;
        }
        if (hovered < 0) {
            return null;
        }
        if (panel != null && panel.cells().containsKey(hovered) && slot(hovered).isEmpty() && rack != null) {
            Component label = rack.label(panelFor, hovered);
            return label == null ? null : List.of(label.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (!carried.isEmpty()) {
            return null;
        }
        ItemStack there = slot(hovered);
        int upgrade = upgradeAt(hovered);
        if (upgrade >= 0 && rack != null) {
            if (there.isEmpty()) {
                return List.of(Component.translatable("cinematicchests.rack.empty").withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), there));
            if (!rack.enabled(upgrade)) {
                lines.add(Component.translatable("cinematicchests.rack.off").withStyle(net.minecraft.ChatFormatting.RED));
            }
            lines.add(Component.translatable(rack.canSwitch(upgrade) ? "cinematicchests.rack.toggle" : "cinematicchests.rack.always_on")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            lines.add(Component.translatable("cinematicchests.rack.settings").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            return lines;
        }
        return there.isEmpty() ? null : Screen.getTooltipFromItem(Minecraft.getInstance(), there);
    }

    @Override
    public Component hint() {
        Component hint = baseHint();
        if (pages <= 1) return hint;
        return Component.translatable("cinematicchests.hint.pages").append("  ·  ").append(hint);
    }

    private Component baseHint() {
        Component sort = canSort() ? Sorting.keyName() : null;
        Component find = slots.isEmpty() ? null : Search.keyName();
        if (sort != null && find != null) return Component.translatable("cinematicchests.hint.sort_search", sort, find);
        if (sort != null) return Component.translatable("cinematicchests.hint.sort", sort);
        if (find != null) return Component.translatable("cinematicchests.hint.search", find);
        return Component.translatable("cinematicchests.hint");
    }

    //? if >=1.21.11 {
    /*@Nullable
    private static net.minecraft.client.renderer.rendertype.RenderType slotQuads;

    /^*
     * Plain coloured quads, as vanilla's debug quads but writing depth, as those did before 1.21.11: a chest is drawn after the
     * scene, and its floor would otherwise cover the slot squares that lie on it.
     ^/
    private static net.minecraft.client.renderer.rendertype.RenderType slotQuads() {
        if (slotQuads == null) {
            // vanilla's debug quads (shaders, uniforms, blending, vertex format), with depth written
            com.mojang.blaze3d.pipeline.RenderPipeline pipeline = com.mojang.blaze3d.pipeline.RenderPipeline
                    .builder(net.minecraft.client.renderer.RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cinematicchests", "pipeline/slot_quads"))
                    // from 26.2 depth is reversed, nearer being greater
                    //? if >=26.2 {
                    /^.withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.GREATER_THAN_OR_EQUAL, true))
                    ^///?} else if >=26.1 {
                    /^.withDepthStencilState(new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.LESS_THAN_OR_EQUAL, true))
                    ^///?} else {
                    .withDepthWrite(true)
                    //?}
                    .withCull(false)
                    .build();
            slotQuads = net.minecraft.client.renderer.rendertype.RenderType.create("cinematicchests_slot_quads",
                    net.minecraft.client.renderer.rendertype.RenderSetup.builder(pipeline).sortOnUpload().createRenderSetup());
        }
        return slotQuads;
    }
    *///?}

    /**
     * The side to turn a stack towards so that its front shows: a storage block whose model faces another way than vanilla's
     * (see {@link StorageBlocks.Entry#itemTurn}) is turned that many quarter turns.
     */
    private static Direction frontOf(ItemStack stack, Direction side) {
        if (!(stack.getItem() instanceof net.minecraft.world.item.BlockItem item)) return side;
        StorageBlocks.Entry entry = StorageBlocks.get(item.getBlock().defaultBlockState());
        Direction turned = side;
        // turning the side the item is drawn towards one way turns the item itself the other way
        for (int i = 0; entry != null && i < entry.itemTurn(); i++) turned = turned.getCounterClockWise();
        return turned;
    }

    /** Moves the GUI drawing to a label's spot, at the label's size, above the scene. */
    private static void pushLabel(GuiGraphics graphics, double x, double y, float scale) {
        //? if >=1.21.11 {
        /*graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        *///?} else {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 200);
        graphics.pose().scale(scale, scale, 1);
        //?}
    }

    private static void popLabel(GuiGraphics graphics) {
        //? if >=1.21.11 {
        /*graphics.pose().popMatrix();
        *///?} else {
        graphics.pose().popPose();
        //?}
    }

    private static boolean ctrlDown() {
        //? if >=1.21.11 {
        /*return Minecraft.getInstance().hasControlDown();
        *///?} else {
        return Screen.hasControlDown();
        //?}
    }

    private static Vec3 cameraPos(Camera camera) {
        //? if >=1.21.11 {
        /*return camera.position();
        *///?} else {
        return camera.getPosition();
        //?}
    }
}
