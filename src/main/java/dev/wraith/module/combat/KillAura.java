package dev.wraith.module.combat;

import dev.wraith.core.RotationManager;
import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Auto-attack with the aim kept out of the camera.
 *
 * Order of operations: pick a target in range, queue the rotation, only swing
 * once that rotation has flushed in a movement packet, then gate the swing on
 * a randomised CPS window.
 */
public final class KillAura extends Module {
    private long nextSwingMs;
    private Entity lastTarget;

    public KillAura() {
        super("KillAura", "Combat");
    }

    @Override
    protected void onEnable() {
        lastTarget = null;
        nextSwingMs = 0L;
    }

    @Override
    protected void onDisable() {
        lastTarget = null;
        RotationManager.get().clear();
    }

    public Entity lastTarget() {
        return lastTarget;
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        double range = cfg().getDouble("aura.range", 3.2D);
        boolean playersOnly = cfg().getBool("aura.playersOnly", true);
        boolean lineOfSight = cfg().getBool("aura.lineOfSight", true);

        Entity target = select(player, range, playersOnly);
        if (target == null) {
            lastTarget = null;
            return;
        }
        lastTarget = target;

        Vec3d aimPoint = aimPoint(target);
        float[] angles = RotationManager.aimAt(player.getEyePos(), aimPoint);
        RotationManager.get().request(angles[0], angles[1]);

        if (!RotationManager.get().converged(player)) {
            return;
        }
        if (lineOfSight && !player.canSee(target)) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now < nextSwingMs) {
            return;
        }

        MC.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        nextSwingMs = now + rollCpsDelay();
    }

    private long rollCpsDelay() {
        int minCps = cfg().getInt("aura.minCps", 8);
        int maxCps = Math.max(minCps + 1, cfg().getInt("aura.maxCps", 13));
        return 1000L / ThreadLocalRandom.current().nextInt(minCps, maxCps + 1);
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
        // Upper chest rather than the entity origin: stable across body yaw
        // changes and inside the hitbox for every standard player model.
        return new Vec3d(
            (box.minX + box.maxX) * 0.5D,
            box.maxY - 0.45D,
            (box.minZ + box.maxZ) * 0.5D
        );
    }
}
