package dev.wraith.module.combat;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Knockback scaling lives in the velocity mixin; this module only owns the
 * numbers. Horizontal and vertical factors are separate because most servers
 * check the horizontal component against the expected delta while vertical
 * desync is far more tolerant.
 */
public final class Velocity extends Module {
    private static Velocity instance;

    public Velocity() {
        super("Velocity", "Combat");
        instance = this;
    }

    public static Velocity get() {
        return instance;
    }

    public float horizontalFactor() {
        return enabled() ? (float) cfg().getDouble("velocity.horizontal", 0.0D) : 1.0F;
    }

    public float verticalFactor() {
        return enabled() ? (float) cfg().getDouble("velocity.vertical", 0.0D) : 1.0F;
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        // No per-tick work: the values are read from the packet mixin.
    }
}
