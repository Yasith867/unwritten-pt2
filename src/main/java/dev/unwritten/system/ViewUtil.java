package dev.unwritten.system;

import dev.unwritten.UnwrittenMod;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ViewUtil {
    private ViewUtil() {
    }

    public static boolean isObservedByAnyPlayer(ServerLevel level, Vec3 target) {
        for (ServerPlayer player : level.players()) {
            if (isLookingAt(player, target, UnwrittenMod.CONFIG.viewDistance, UnwrittenMod.CONFIG.viewHalfAngleDegrees)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isLookingAt(ServerPlayer player, Entity entity) {
        return isLookingAt(player, entity.getBoundingBox().getCenter(), UnwrittenMod.CONFIG.viewDistance,
            UnwrittenMod.CONFIG.viewHalfAngleDegrees);
    }

    public static boolean isLookingAt(ServerPlayer player, Vec3 target, double maximumDistance, double halfAngleDegrees) {
        Vec3 eye = player.getEyePosition();
        Vec3 delta = target.subtract(eye);
        double squaredDistance = delta.lengthSqr();
        if (squaredDistance > maximumDistance * maximumDistance || squaredDistance < 0.0001) {
            return false;
        }

        double requiredDot = Math.cos(Math.toRadians(halfAngleDegrees));
        if (player.getViewVector(1.0f).normalize().dot(delta.normalize()) < requiredDot) {
            return false;
        }

        HitResult hit = player.level().clip(new ClipContext(
            eye,
            target,
            ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE,
            player
        ));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(target) < 0.8;
    }
}
