package dev.wraith.module.movement;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Velocity-based flight assist: jump rises, sneak sinks, releasing holds
 * altitude, WASD moves at the configured speed. No creative abilities, so the
 * motion stays inside what the server can accept as ordinary movement.
 */
public final class Fly extends Module {
    private static final double HARD_CEILING = 0.5D;
    private static final double VERTICAL_STEP = 0.08D;

    public Fly() {
        super("Fly", "Movement");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        double speed = Math.min(cfg().getDouble("fly.speed", 0.28D), HARD_CEILING);
        Vec3d velocity = player.getVelocity();

        double y = velocity.y;
        if (MC.options.jumpKey.isPressed()) {
            y = VERTICAL_STEP;
        } else if (MC.options.sneakKey.isPressed()) {
            y = -VERTICAL_STEP;
        } else if (!player.isOnGround()) {
            y = 0.0D;
        }

        double x = velocity.x;
        double z = velocity.z;
        double forward = player.forwardSpeed;
        double strafe = player.sidewaysSpeed;
        if (!player.isOnGround() && (forward != 0.0D || strafe != 0.0D)) {
            double radians = Math.toRadians(player.getYaw());
            double dx = -Math.sin(radians) * forward + Math.cos(radians) * strafe;
            double dz = Math.cos(radians) * forward + Math.sin(radians) * strafe;
            double length = Math.hypot(dx, dz);
            if (length > 1.0E-4D) {
                x = dx / length * speed;
                z = dz / length * speed;
            }
        }

        player.setVelocity(x, y, z);
        player.velocityDirty = true;
    }
}
