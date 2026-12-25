package dev.wraith.module.movement;

import dev.wraith.module.Module;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Walks on fluid surfaces by holding a small upward velocity while the feet
 * block is water. The clamp keeps the vertical delta under one block per tick
 * so the motion is indistinguishable from swimming upward.
 */
public final class Jesus extends Module {
    private static final double SURFACE_LIFT = 0.045D;

    public Jesus() {
        super("Jesus", "Movement");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        BlockPos feet = player.getBlockPos();
        BlockState state = MC.world.getBlockState(feet);
        boolean inWater = state.isOf(Blocks.WATER) || state.getFluidState().isStill();
        if (!inWater) {
            return;
        }

        boolean surface = MC.world.getBlockState(feet.up()).isAir();
        if (!surface) {
            return;
        }

        Vec3d velocity = player.getVelocity();
        double lift = Math.min(cfg().getDouble("jesus.lift", SURFACE_LIFT), 0.12D);
        player.setVelocity(velocity.x, lift, velocity.z);
        player.velocityDirty = true;
    }
}
