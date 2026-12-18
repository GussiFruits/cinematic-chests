package com.cinematicchests.mixin;

import com.cinematicchests.StorageBlocks;
import com.cinematicchests.client.StorageNames;
import dev.dyslexic.cinematic.client.ClientStation;
import dev.dyslexic.cinematic.client.Reach;
import dev.dyslexic.cinematic.client.Scene;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Storage opens from about where you stand. A scene that would first walk you more than a couple of blocks is refused as
 * "Too far", and one that would walk you round something as "The way is blocked", as Cinematic Interactions refuses any
 * station it can't reach (a notice, or the usual window, as its setting says). Moving on to storage from a scene already
 * playing walks as before.
 * <p>
 * "In the way: …" names the block in the way by its block name, which for some storage blocks is a template (see
 * {@link StorageNames}). The block's position is noted as it is looked up, then used to name it by the item it gives.
 */
@Mixin(value = Reach.class, remap = false)
public abstract class ReachMixin {
    @Unique
    private static BlockPos cinematicchests$looked;

    @Redirect(method = {"planHere", "planBeside"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", remap = true))
    private static BlockState cinematicchests$note(Level level, BlockPos pos) {
        cinematicchests$looked = pos;
        return level.getBlockState(pos);
    }

    @Redirect(method = {"planHere", "planBeside"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getName()Lnet/minecraft/network/chat/MutableComponent;", remap = true))
    private static MutableComponent cinematicchests$name(Block block) {
        return StorageNames.of(block, cinematicchests$looked);
    }

    /** The furthest a storage scene walks you before it begins, in blocks. */
    @Unique
    private static final double CINEMATICCHESTS$MAX_WALK = 2.0;
    /** How much longer than the straight line to its end a walk may be before it counts as going round something. */
    @Unique
    private static final double CINEMATICCHESTS$DETOUR = 0.5;
    /** The furthest from the block's middle a storage scene may leave you standing (a scene played from where you stand, leaning in). */
    @Unique
    private static final double CINEMATICCHESTS$MAX_STAND = 2.5;

    // every way Cinematic Interactions plans a scene: walking up, working beside, or from where you stand
    @Inject(method = {"plan", "planBeside", "planHere"}, at = @At("RETURN"), cancellable = true)
    private static void cinematicchests$nearOnly(ClientStation station, LocalPlayer player, CallbackInfoReturnable<Reach.Plan> cir) {
        Reach.Plan plan = cir.getReturnValue();
        if (plan == null || !plan.scene() || Scene.active() || StorageBlocks.get(player.level().getBlockState(station.pos)) == null
                // a worn backpack this add-on has just set down in front of the player: always near, never in the way
                || station.pos.equals(com.cinematicchests.client.StorageScene.setDownHere)) {
            return;
        }
        Vec3 from = player.position();
        Vec3 at = from;
        double walk = 0;
        for (Vec3 point : plan.path()) {
            walk += cinematicchests$flat(at, point);
            at = point;
        }
        if (plan.feet() != null) {
            walk += cinematicchests$flat(at, plan.feet());
            at = plan.feet();
        }
        Vec3 middle = Vec3.atCenterOf(station.pos);
        if (walk > cinematicchests$flat(from, at) + CINEMATICCHESTS$DETOUR) {
            cir.setReturnValue(new Reach.Plan(false, List.of(), from, "the way round is blocked", Reach.Reason.BLOCKED, null));
        } else if (walk > CINEMATICCHESTS$MAX_WALK || cinematicchests$flat(at, middle) > CINEMATICCHESTS$MAX_STAND) {
            cir.setReturnValue(new Reach.Plan(false, List.of(), from, "too far to walk", Reach.Reason.TOO_FAR, null));
        }
    }

    @Unique
    private static double cinematicchests$flat(Vec3 a, Vec3 b) {
        double x = b.x - a.x, z = b.z - a.z;
        return Math.sqrt(x * x + z * z);
    }
}
