package dev.wraith.module.movement;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;

/** Keeps the sprint state on whenever the player is moving forward. */
public final class Sprint extends Module {
    public Sprint() {
        super("Sprint", "Movement");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (player.isSneaking() || player.isUsingItem()) {
            return;
        }
        if (MC.options.forwardKey.isPressed() && !player.isSprinting()) {
            player.setSprinting(true);
        }
    }
}
