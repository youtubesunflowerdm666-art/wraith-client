package dev.wraith.module.movement;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Ground-acceleration speed: distance per tick is clamped to a configurable
 * ceiling so the movement stays inside the prediction envelope a moving player
 * can legitimately occupy.
 */
public final class Speed extends Module {
    private static final double HARD_CEILING = 0.72D;

    public Speed() {
        super("Speed", "Movement");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (player.isSneaking() || player.isUsingItem()) {
            return;
        }
        double forward = player.forwardSpeed;
        double strafe = player.sidewaysSpeed;
        if (forward == 0.0D && strafe == 0.0D) {
            return;
        }

        double radians = Math.toRadians(player.getYaw());
        double dx = -Math.sin(radians) * forward + Math.cos(radians) * strafe;
        double dz = Math.cos(radians) * forward + Math.sin(radians) * strafe;
        double length = Math.hypot(dx, dz);
        if (length < 1.0E-4D) {
            return;
        }
        dx /= length;
        dz /= length;

        double ceiling = Math.min(cfg().getDouble("speed.perTick", 0.34D), HARD_CEILING);
        Vec3d velocity = player.getVelocity();
        double nextX = clamp(velocity.x + dx * ceiling, ceiling);
        double nextZ = clamp(velocity.z + dz * ceiling, ceiling);

        double y = velocity.y;
        if (player.isOnGround()) {
            y = Math.max(y, 0.0D);
        }

        player.setVelocity(nextX, y, nextZ);
        player.velocityDirty = true;
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }
}
