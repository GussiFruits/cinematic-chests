package com.cinematicchests.client;

import com.cinematicchests.CinematicChests;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Method;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * Searching a storage from its scene, as Quark's chest search does in the window: a key opens a line to type in, and items that
 * don't match are dimmed. With Quark installed and its chest searching on, its own matching is used (names, tooltips, mods,
 * creative tabs...), so the scene finds what the window would; otherwise the item's name and id. As in EMI, "#tag"
 * searches item tags and "$words" tooltips, either way. Quark is reached by name only.
 */
public final class Search {
    private Search() {}

    @Nullable
    private static KeyMapping key;

    /** The key that opens the search line: F by default, listed under Cinematic Chests. */
    static void registerKey(RegisterKeyMappingsEvent event) {
        key = new KeyMapping("key.cinematicchests.search", KeyConflictContext.GUI, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F,
                "key.categories.cinematicchests");
        event.register(key);
    }

    /** Whether a keyboard key pressed in a scene is the search key. */
    static boolean isSearchKey(int value) {
        if (key == null || key.isUnbound() || key.getKey().getType() != InputConstants.Type.KEYSYM || key.getKey().getValue() != value) {
            return false;
        }
        KeyModifier modifier = key.getKeyModifier();
        return modifier == KeyModifier.NONE || modifier.isActive(KeyConflictContext.GUI);
    }

    /** The key's name for the hint line, or null when it is unbound. */
    @Nullable
    static Component keyName() {
        return key == null || key.isUnbound() ? null : key.getTranslatedKeyMessage();
    }

    // ---- the search line --------------------------------------------------------------------------------

    /** Set while the scene's text line is this search (not an anvil's name), so it is labelled "Search". */
    private static boolean open;
    /** The key that opened the line also types its letter next: that one is dropped. */
    private static boolean dropNextChar;

    static void opened() {
        open = true;
        dropNextChar = true;
    }

    static void closed() {
        open = false;
        dropNextChar = false;
    }

    public static boolean isOpen() {
        return open;
    }

    /** Whether to drop a typed character: the search key's own letter, typed as it opened the line. */
    public static boolean dropChar() {
        boolean drop = dropNextChar;
        dropNextChar = false;
        return drop;
    }

    /** A new frame: the opening key's letter, if any, came with it. */
    static void frame() {
        dropNextChar = false;
    }

    // ---- matching ----------------------------------------------------------------------------------------

    @Nullable
    private static Object quarkModule;
    @Nullable
    private static Method quarkMatch;
    @Nullable
    private static Method quarkEnabled;
    private static boolean lookedForQuark;

    /** Whether {@code stack} is one of the things searched for; every stack matches an empty search. */
    static boolean matches(ItemStack stack, String query) {
        String text = query.trim();
        if (text.isEmpty()) {
            return true;
        }
        if (stack.isEmpty()) {
            return false;
        }
        // the prefixes EMI searches with; Quark has neither of its own
        if (text.startsWith("#")) {
            // "#gem" finds what is tagged so (c:gems, c:gems/diamond...)
            String tag = text.substring(1).toLowerCase(Locale.ROOT);
            return !tag.isEmpty() && stack.getTags().anyMatch(t -> t.location().toString().contains(tag));
        }
        if (text.startsWith("$")) {
            // "$sharpness" finds what says so anywhere in its tooltip
            String words = text.substring(1).toLowerCase(Locale.ROOT);
            return !words.isEmpty() && tooltipContains(stack, words);
        }
        Boolean quark = quarkMatches(stack, text);
        if (quark != null) {
            return quark;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(lower)) {
            return true;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        // "@mod" finds a mod's items, as in the creative search
        return lower.startsWith("@") ? id.startsWith(lower.substring(1)) : id.contains(lower);
    }

    private static boolean tooltipContains(ItemStack stack, String words) {
        Minecraft mc = Minecraft.getInstance();
        try {
            for (Component line : stack.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.Default.NORMAL)) {
                if (ChatFormatting.stripFormatting(line.getString()).toLowerCase(Locale.ROOT).contains(words)) {
                    return true;
                }
            }
        } catch (RuntimeException e) {
            // a mod's tooltip that fails outside its own screen: that item just doesn't match
        }
        return false;
    }

    /** Quark's answer, or null when Quark isn't there, its chest searching is off, or it can't be asked. */
    @Nullable
    private static Boolean quarkMatches(ItemStack stack, String text) {
        findQuark();
        if (quarkModule == null || quarkMatch == null) {
            return null;
        }
        try {
            if (quarkEnabled != null && !(boolean) quarkEnabled.invoke(quarkModule)) {
                return null;
            }
            return (boolean) quarkMatch.invoke(quarkModule, stack, text);
        } catch (ReflectiveOperationException | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] Quark's chest search failed; searching by name instead", e);
            quarkModule = null;
            return null;
        }
    }

    private static void findQuark() {
        if (lookedForQuark) {
            return;
        }
        lookedForQuark = true;
        if (!ModList.get().isLoaded("quark")) {
            return;
        }
        try {
            Class<?> module = Class.forName("org.violetmoon.quark.content.client.module.ChestSearchingModule");
            Object zeta = Class.forName("org.violetmoon.quark.base.Quark").getField("ZETA").get(null);
            Object modules = zeta.getClass().getField("modules").get(zeta);
            Object instance = modules.getClass().getMethod("get", Class.class).invoke(modules, module);
            if (instance == null) {
                return;
            }
            quarkMatch = instance.getClass().getMethod("namesMatch", ItemStack.class, String.class);
            quarkEnabled = instance.getClass().getMethod("isEnabled");
            quarkModule = instance;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            CinematicChests.LOGGER.warn("[Cinematic Chests] this Quark version's chest search can't be used in scenes; searching by name", e);
        }
    }
}
