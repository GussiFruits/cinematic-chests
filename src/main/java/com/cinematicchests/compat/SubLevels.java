package com.cinematicchests.compat;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sable's sub-levels (the ships of Create: Aeronautics): their blocks are kept far out in the world, and shown moved and
 * turned to where the ship is. Through Sable Companion, which Sable carries; with no Sable, points stay as they are.
 */
public final class SubLevels {
    private SubLevels() {}

    private static final boolean PRESENT = present();

    private static boolean present() {
        try {
            Class.forName("dev.ryanhcode.sable.companion.SableCompanion", false, SubLevels.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Where {@code at} (a point on a ship's blocks) is shown in the world; anything else as it is. */
    public static Vec3 inWorld(Level level, Vec3 at) {
        //? if >=1.21 && <1.21.2 {
        if (PRESENT) return Companion.inWorld(level, at);
        //?}
        return at;
    }

    //? if >=1.21 && <1.21.2 {
    /** Kept apart so nothing loads Sable Companion's classes unless it is there. */
    private static final class Companion {
        static Vec3 inWorld(Level level, Vec3 at) {
            return dev.ryanhcode.sable.companion.SableCompanion.INSTANCE.projectOutOfSubLevel(level, at);
        }
    }
    //?}
}
