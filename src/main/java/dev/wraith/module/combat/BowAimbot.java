package dev.wraith.module.combat;

import dev.wraith.core.RotationManager;
import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArrowItem;
import net.minecraft.item.BowItem;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;

/**
 * Full-draw bow assist. Silent aim at the nearest target with drop
 * compensation (arrow speed 3.0, drag 0.99, gravity 0.05 per tick), holds the
 * draw until the server-side pull is a complete draw, then releases. A
 * complete draw is what sets the arrow critical flag in BowItem.onStoppedUsing.
 */
public final class BowAimbot extends Module {
    private static final double ARROW_SPEED = 3.0D;
    private static final double DRAG = 0.99D;
    private static final double GRAVITY = 0.05D;
    private static final int FULL_DRAW_TICKS = 20;

    public BowAimbot() {
        super("BowAimbot", "Combat");
    }

    @Override
    protected void onDisable() {
        if (RotationManager.get() != null) {
            RotationManager.get().clear();
        }
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (MC.currentScreen != null || MC.interactionManager == null) {
            return;
        }
        if (!(player.getMainHandStack().getItem() instanceof BowItem)) {
            return;
        }
        boolean drawing = player.isUsingItem() && player.getActiveHand() == Hand.MAIN_HAND;
        if (!drawing && !hasArrows(player)) {
            return;
        }

        boolean playersOnly = cfg().getBool("bow.playersOnly", true);
        boolean lineOfSight = cfg().getBool("bow.lineOfSight", true);
        double range = MathHelper.clamp(cfg().getDouble("bow.range", 48.0D), 4.0D, 128.0D);
        Entity target = select(player, range, playersOnly);
        if (target == null || (lineOfSight && !player.canSee(target))) {
            return;
        }

        Vec3d eye = player.getEyePos();
        Vec3d aimPoint = aimPoint(target);
        float[] angles = RotationManager.aimAt(eye, aimPoint);
        if (cfg().getBool("bow.ballistic", true)) {
            angles = solve(eye, aimPoint, angles[0], player.getMovement(), player.isOnGround());
        }
        RotationManager.get().request(angles[0], angles[1]);

        if (cfg().getBool("bow.autoUse", true) && !drawing) {
            MC.interactionManager.interactItem(player, Hand.MAIN_HAND);
            return;
        }
        if (!drawing) {
            return;
        }
        if (!RotationManager.get().converged(player)) {
            return;
        }
        int margin = MathHelper.clamp(cfg().getInt("bow.releaseMargin", 3), 0, 40);
        if (player.getItemUseTime() >= FULL_DRAW_TICKS + margin) {
            MC.interactionManager.stopUsingItem(player);
        }
    }

    private boolean hasArrows(ClientPlayerEntity player) {
        return player.getInventory().contains(stack -> stack.getItem() instanceof ArrowItem);
    }

    private Entity select(ClientPlayerEntity player, double range, boolean playersOnly) {
        double r2 = range * range;
        return MC.world.getEntitiesByClass(
                LivingEntity.class,
                player.getBoundingBox().expand(range),
                e -> e != player && e.isAlive() && (!playersOnly || e instanceof PlayerEntity))
            .stream()
            .filter(e -> player.squaredDistanceTo(e) <= r2)
            .min(Comparator.comparingDouble(player::squaredDistanceTo))
            .orElse(null);
    }

    private static Vec3d aimPoint(Entity target) {
        Box box = target.getBoundingBox();
        return new Vec3d(
            (box.minX + box.maxX) * 0.5D,
            box.maxY - 0.45D,
            (box.minZ + box.maxZ) * 0.5D
        );
    }

    /**
     * Yaw is corrected for the shooter's own motion, then pitch is found by
     * bisection on the simulated trajectory so the arrow crosses the target's
     * horizontal plane at the target's height.
     */
    private static float[] solve(Vec3d eye, Vec3d target, float directYaw, Vec3d motion, boolean onGround) {
        double h = Math.hypot(target.x - eye.x, target.z - eye.z);
        if (h < 0.5D) {
            return new float[] {directYaw, RotationManager.aimAt(eye, target)[1]};
        }
        float yaw = directYaw;
        float pitch = 0.0F;
        for (int pass = 0; pass < 3; pass++) {
            pitch = solvePitch(eye, target, yaw, h, motion, onGround);
            double cp = Math.cos(Math.toRadians(pitch));
            double vx = -Math.sin(Math.toRadians(yaw)) * cp * ARROW_SPEED + motion.x;
            double vz = Math.cos(Math.toRadians(yaw)) * cp * ARROW_SPEED + motion.z;
            float effective = (float) Math.toDegrees(Math.atan2(-vx, vz));
            yaw = MathHelper.wrapDegrees(yaw + MathHelper.wrapDegrees(directYaw - effective));
        }
        return new float[] {yaw, pitch};
    }

    private static float solvePitch(Vec3d eye, Vec3d target, float yaw, double h, Vec3d motion, boolean onGround) {
        float lo = -80.0F;
        float hi = 80.0F;
        for (int i = 0; i < 26; i++) {
            float mid = (lo + hi) * 0.5F;
            double error = miss(eye, target, yaw, mid, h, motion, onGround);
            if (error > 0.0D) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) * 0.5F;
    }

    /** Simulates the arrow; positive result means it crossed above the target. */
    private static double miss(Vec3d eye, Vec3d target, float yaw, float pitch, double h, Vec3d motion, boolean onGround) {
        double sy = Math.sin(Math.toRadians(yaw));
        double cy = Math.cos(Math.toRadians(yaw));
        double sp = Math.sin(Math.toRadians(pitch));
        double cp = Math.cos(Math.toRadians(pitch));
        double vx = -sy * cp * ARROW_SPEED + motion.x;
        double vy = -sp * ARROW_SPEED + (onGround ? 0.0D : motion.y);
        double vz = cy * cp * ARROW_SPEED + motion.z;

        double tx = target.x - eye.x;
        double tz = target.z - eye.z;
        double px = 0.0D;
        double py = 0.0D;
        double pz = 0.0D;
        for (int tick = 0; tick < 600; tick++) {
            double nx = px + vx;
            double ny = py + vy;
            double nz = pz + vz;
            vx *= DRAG;
            vy = vy * DRAG - GRAVITY;
            vz *= DRAG;

            double alongPrev = (px * tx + pz * tz) / h;
            double along = (nx * tx + nz * tz) / h;
            if (along >= h) {
                double span = along - alongPrev;
                double frac = span <= 1.0E-7D ? 1.0D : (h - alongPrev) / span;
                double y = eye.y + py + (ny - py) * frac;
                return y - target.y;
            }
            px = nx;
            py = ny;
            pz = nz;
        }
        return 1.0E6D;
    }
}
