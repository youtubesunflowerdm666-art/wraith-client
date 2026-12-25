package dev.wraith.module.combat;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;

/**
 * Extends the local entity interaction range while enabled. The attribute is
 * what the client-side ray trace reads, so widening it lets swings and the
 * KillAura selector resolve past the vanilla 3.0.
 */
public final class Reach extends Module {
    private static final double VANILLA_REACH = 3.0D;
    private static final double HARD_CEILING = 4.5D;

    public Reach() {
        super("Reach", "Combat");
    }

    @Override
    protected void onEnable() {
        apply(VANILLA_REACH);
    }

    @Override
    protected void onDisable() {
        apply(VANILLA_REACH);
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        apply(Math.min(cfg().getDouble("reach.blocks", 3.6D), HARD_CEILING));
    }

    private void apply(double value) {
        if (MC.player == null) {
            return;
        }
        EntityAttributeInstance instance =
            MC.player.getAttributeInstance(EntityAttributes.ENTITY_INTERACTION_RANGE);
        if (instance == null) {
            return;
        }
        if (Math.abs(instance.getBaseValue() - value) > 1.0E-3D) {
            instance.setBaseValue(value);
        }
    }
}
