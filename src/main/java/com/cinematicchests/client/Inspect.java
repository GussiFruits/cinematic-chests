package com.cinematicchests.client;

import com.cinematicchests.StorageBlocks;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dyslexic.cinematic.api.AddonStations;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * {@code /cinematicchests inspect}, a client command for whoever writes container or lid files: what the block looked at is,
 * its state, and what this mod and Cinematic Interactions make of it (the container rule it got, its lid, its station).
 * <p>
 * {@code /cinematicchests holdopen}: the lid of the block looked at opens and stays open, with no scene, so it can be seen
 * from every side; again, it closes.
 */
public final class Inspect {
    private Inspect() {}

    /** The command, for any loader's client command source. */
    public static <S> LiteralArgumentBuilder<S> command() {
        return LiteralArgumentBuilder.<S>literal("cinematicchests")
                .then(LiteralArgumentBuilder.<S>literal("inspect").executes(context -> {
                    run();
                    return 1;
                }))
                .then(LiteralArgumentBuilder.<S>literal("holdopen").executes(context -> {
                    holdOpen();
                    return 1;
                }));
    }

    /** Holds the lid of the block looked at open, or lets it close. */
    public static void holdOpen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Component line;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            line = Component.literal("[Cinematic Chests] Look at a block with a lid.").withStyle(ChatFormatting.YELLOW);
        } else {
            //? if !fabric {
            Boolean held = Lids.toggleHeld(hit.getBlockPos(), mc.level.getBlockState(hit.getBlockPos()));
            line = held == null ? Component.literal("[Cinematic Chests] That block has no lid that opens.").withStyle(ChatFormatting.YELLOW)
                    : Component.literal("[Cinematic Chests] Lid " + (held ? "held open." : "let go.")).withStyle(ChatFormatting.GOLD);
            //?} else {
            /*line = Component.literal("[Cinematic Chests] Lids aren't drawn on Fabric yet.").withStyle(ChatFormatting.YELLOW);
            *///?}
        }
        say(mc, line);
    }

    private static void say(Minecraft mc, Component line) {
        //? if >=26.1 {
        /*mc.player.sendSystemMessage(line);
        *///?} else {
        mc.player.displayClientMessage(line, false);
        //?}
    }

    /** Says, in chat, what the block looked at is to this mod. */
    public static void run() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        List<Component> lines = lines(mc);
        for (Component line : lines) say(mc, line);
    }

    private static List<Component> lines(Minecraft mc) {
        List<Component> out = new ArrayList<>();
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            out.add(Component.literal("[Cinematic Chests] Look at a block to inspect it.").withStyle(ChatFormatting.YELLOW));
            return out;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        out.add(Component.literal("[Cinematic Chests] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()).withStyle(ChatFormatting.WHITE)));
        String properties = state.getProperties().stream()
                .map(p -> p.getName() + "=" + name(state, p))
                .collect(Collectors.joining(", "));
        out.add(line("state", properties.isEmpty() ? "(no properties)" : properties));

        StorageBlocks.Entry entry = StorageBlocks.get(state);
        if (entry == null) {
            out.add(line("container", "none (no container rule names this block)"));
        } else {
            out.add(line("container", entry.shape().name().toLowerCase(java.util.Locale.ROOT)
                    + (entry.vanilla() ? ", vanilla" : "") + ", from " + entry.source()));
            out.add(line("front", "turn " + entry.turn() + ", item turn " + entry.itemTurn() + ", usable sides " + entry.sides(state)));
            if (!entry.slots().isEmpty()) out.add(line("slots", entry.slots() + " of the block's own"));
            out.add(line("tanks", entry.tanks().isEmpty() ? "none" : entry.tanks()));
        }

        //? if !fabric {
        com.cinematicchests.LidRule lid = Lids.lidOf(state);
        if (lid == null) {
            out.add(line("lid", "none"));
        } else {
            out.add(line("lid", lid.source() + (lid.keptShut(state) ? " (kept shut in this state)" : "")));
        }
        //?}

        AddonStations.Definition station = AddonStations.forBlock(state);
        if (station == null) {
            out.add(line("station", entry != null && entry.vanilla() ? "Cinematic Interactions' own" : "none"));
        } else {
            out.add(line("station", station.id() + (StorageBlocks.owns(station.id()) ? " (this mod's)" : " (another add-on's)")));
        }
        return out;
    }

    private static MutableComponent line(String label, String value) {
        return Component.literal("  " + label + ": ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(value).withStyle(ChatFormatting.WHITE));
    }

    private static <T extends Comparable<T>> String name(BlockState state, net.minecraft.world.level.block.state.properties.Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
