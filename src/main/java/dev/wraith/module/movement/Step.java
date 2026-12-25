package dev.wraith.module.movement;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

/**
 * Step height is an attribute in 1.20.6+. The ceiling stays under two blocks
 * so the climb never matches the wall-climb shape stair heuristics look for.
 */
public final class Step extends Module {
    private static final double DEFAULT_STEP = 0.6D;
    private static final double CEILING = 1.25D;

    public Step() {
        super("Step", "Movement");
    }

    @Override
    protected void onEnable() {
        apply(cfg().getDouble("step.height", 1.0D));
    }

    @Override
    protected void onDisable() {
        apply(DEFAULT_STEP);
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        apply(Math.min(cfg().getDouble("step.height", 1.0D), CEILING));
    }

    private void apply(double value) {
        if (MC.player == null) {
            return;
        }
        EntityAttributeInstance instance =
            MC.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (instance == null) {
            return;
        }
        double clamped = Math.min(value, CEILING);
        if (Math.abs(instance.getBaseValue() - clamped) > 1.0E-3D) {
            instance.setBaseValue(clamped);
        }
    }
}
