package dev.wraith.core;

import dev.wraith.config.Config;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Silent rotation store. Modules request an aim rotation; the yaw/pitch is
 * written into the player only for the duration of one sendMovementPackets
 * call, then restored. The server sees the aim, the local camera does not.
 *
 * Every emitted angle is snapped to the mouse-sensitivity GCD grid. Vanilla
 * mouse input can only ever produce multiples of that step, so an unsnapped
 * angle is a free detection for any rotation check.
 */
public final class RotationManager {
    private static RotationManager instance;

    private final Config config;

    private float targetYaw;
    private float targetPitch;
    private boolean pending;
    private boolean applied;
    private float savedYaw;
    private float savedPitch;

    private RotationManager(Config config) {
        this.config = config;
    }

    public static void create(Config config) {
        instance = new RotationManager(config);
    }

    public static RotationManager get() {
        return instance;
    }

    /** Queue an absolute aim rotation. Deltas are clamped one step per call. */
    public void request(float yaw, float pitch) {
        this.targetYaw = MathHelper.wrapDegrees(yaw);
        this.targetPitch = MathHelper.clamp(pitch, -90.0F, 90.0F);
        this.pending = true;
    }

    public void clear() {
        this.pending = false;
    }

    public boolean pending() {
        return pending;
    }

    public float serverYaw(ClientPlayerEntity player) {
        return pending ? targetYaw : player.getYaw();
    }

    public float serverPitch(ClientPlayerEntity player) {
        return pending ? targetPitch : player.getPitch();
    }

    public void apply(ClientPlayerEntity player) {
        // Start clean every call: a RETURN-side restore with stale saved angles
        // would pin the camera to an old yaw on ticks without a queued aim.
        applied = false;
        if (!pending) {
            return;
        }
        savedYaw = player.getYaw();
        savedPitch = player.getPitch();
        applied = true;

        float yawStep = (float) config.getDouble("rotation.stepYaw", 32.0D);
        float pitchStep = (float) config.getDouble("rotation.stepPitch", 24.0D);

        float nextYaw = approach(savedYaw, targetYaw, yawStep);
        float nextPitch = approach(savedPitch, targetPitch, pitchStep);

        float gcd = sensitivityGcd();
        if (gcd > 0.0F) {
            nextYaw = snap(nextYaw, gcd);
            nextPitch = snap(nextPitch, gcd);
        }

        player.setYaw(nextYaw);
        player.setPitch(nextPitch);

        if (Math.abs(MathHelper.wrapDegrees(nextYaw - targetYaw)) < 0.5F
            && Math.abs(nextPitch - targetPitch) < 0.5F) {
            pending = false;
        }
    }

    public void restore(ClientPlayerEntity player) {
        if (!applied) {
            return;
        }
        applied = false;
        player.setYaw(savedYaw);
        player.setPitch(savedPitch);
    }

    /** Drops a queued aim and any applied override; used on death and unload. */
    public void release(ClientPlayerEntity player) {
        pending = false;
        if (applied && player != null) {
            applied = false;
            player.setYaw(savedYaw);
            player.setPitch(savedPitch);
        }
    }

    /** True once the aim is close enough that an attack is not a snap. */
    public boolean converged(ClientPlayerEntity player) {
        float yaw = serverYaw(player);
        float pitch = serverPitch(player);
        return Math.abs(MathHelper.wrapDegrees(yaw - targetYaw)) < 4.0F
            && Math.abs(pitch - targetPitch) < 6.0F;
    }

    public static float[] aimAt(Vec3d from, Vec3d to) {
        Vec3d delta = to.subtract(from);
        double horizontal = Math.hypot(delta.x, delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0D);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        return new float[] {MathHelper.wrapDegrees(yaw), pitch};
    }

    private static float approach(float current, float target, float step) {
        float delta = MathHelper.wrapDegrees(target - current);
        if (Math.abs(delta) <= step) {
            return target;
        }
        return current + Math.signum(delta) * step;
    }

    private static float snap(float angle, float gcd) {
        return Math.round(angle / gcd) * gcd;
    }

    private float sensitivityGcd() {
        double sens = net.minecraft.client.MinecraftClient.getInstance()
            .options.getMouseSensitivity().getValue();
        if (sens <= 0.0D) {
            return 0.0F;
        }
        double f = sens * 0.6D + 0.2D;
        return (float) (f * f * f * 1.2D);
    }
}
