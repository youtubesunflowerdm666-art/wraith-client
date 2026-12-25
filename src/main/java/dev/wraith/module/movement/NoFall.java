package dev.wraith.module.movement;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;

/**
 * Fall damage negation by clearing the tracked fall distance. The clear is
 * only applied below the configured fall ceiling so the motion keeps reading
 * as a desync rather than a teleport.
 */
public final class NoFall extends Module {
    public NoFall() {
        super("NoFall", "Movement");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        double ceiling = cfg().getDouble("nofall.maxFall", 3.0D);
        if (player.getVelocity().y > -0.55D) {
            return;
        }
        if (player.fallDistance > ceiling) {
            return;
        }
        player.fallDistance = 0.0F;
        player.velocityDirty = true;
    }
}
