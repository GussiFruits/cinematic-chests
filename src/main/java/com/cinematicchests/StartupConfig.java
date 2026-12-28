package com.cinematicchests;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Which modded blocks get a storage scene, on top of the container files of the server's data ({@link ContainerRule}). Only the
 * server's copy is used: players are sent the list it builds ({@link ContainerSync}).
 */
public final class StartupConfig {
    private StartupConfig() {}

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("Modded storage blocks. Only the server's copy is used (in single player, yours); players get its list.",
                        "Changes apply after a restart. Data packs and other mods can add more with container files.")
                .push("modded");
    }

    public static final ModConfigSpec.BooleanValue AUTO_DETECT = BUILDER
            .comment("Give a scene to modded blocks that extend vanilla's chest, ender chest, barrel or shulker box")
            .define("autoDetect", true);

    public static final ModConfigSpec.BooleanValue BUILT_IN = BUILDER
            .comment("Use this add-on's own container files for the mods it supports out of the box, when they are installed:",
                    "Sophisticated Storage and Backpacks, Farmer's Delight, Macaw's Furniture, The Graveyard, Mebahel's Draugr")
            .define("builtInSupport", true);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXTRA = BUILDER
            .comment("More blocks, as \"modid:block=shape\". * matches any characters, so \"somemod:*_chest=chest\" adds a whole family.",
                    "A shape listed here overrides a detected one. Shapes:",
                    "  chest   - chest-shaped with a lid: the items lie inside",
                    "  barrel  - the items lie on its top (facing up) or sit on its front (facing sideways)",
                    "  shulker - a box whose lid lifts: the items sit in the opening",
                    "  front   - anything else: the items sit upright on its front face",
                    "  top     - worked from its front, the items lie on its top (however tall the block is)",
                    "  coffin  - two blocks long, a lid that slides off: the items lie inside",
                    "A front-worked shape can add _back, _cw or _ccw when the block's model faces another way than its facing:",
                    "the opposite side, or the side a quarter turn clockwise or counter-clockwise (seen from above), as in \"somemod:*_drawer=front_cw\".",
                    "If its item then shows the wrong side in a scene, add /N for the item's own quarter turns clockwise (\"=front_back/1\").",
                    "The block must open a container when right-clicked. Example: " + StorageBlocks.EXAMPLE_EXTRA)
            //? if forge {
            /*.defineListAllowEmpty(List.of("extraContainers"), List::of, o -> o instanceof String);
            *///?} else {
            .defineListAllowEmpty("extraContainers", List.of(), () -> "modid:block=front", o -> o instanceof String);
            //?}

    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXCLUDED = BUILDER
            .comment("Block ids that keep their normal window, even if detected (vanilla ones too, e.g. \"minecraft:barrel\"); * works here too")
            //? if forge {
            /*.defineListAllowEmpty(List.of("excluded"), List::of, o -> o instanceof String);
            *///?} else {
            .defineListAllowEmpty("excluded", List.of(), () -> "modid:block", o -> o instanceof String);
            //?}

    static {
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();
}
