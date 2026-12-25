package dev.wraith.module.world;

import dev.wraith.core.RotationManager;
import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Places a block under the player while airborne.
 *
 * The placement rotation goes through RotationManager so the server sees the
 * aim, and the module never places more than one block per tick.
 */
public final class Scaffold extends Module {
    private int lastPlaceTick;

    public Scaffold() {
        super("Scaffold", "World");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (MC.currentScreen != null) {
            return;
        }
        int tick = player.age;
        if (tick == lastPlaceTick) {
            return;
        }

        int hotbarSlot = findBlockSlot(player);
        if (hotbarSlot < 0) {
            return;
        }

        BlockPos below = player.getBlockPos().down();
        if (!MC.world.getBlockState(below).isReplaceable()) {
            return;
        }

        Vec3d centre = Vec3d.ofCenter(below);
        float[] angles = RotationManager.aimAt(player.getEyePos(),
            new Vec3d(centre.x, centre.y + 0.5D, centre.z));
        RotationManager.get().request(angles[0], angles[1]);

        if (player.getInventory().getSelectedSlot() != hotbarSlot) {
            player.getInventory().setSelectedSlot(hotbarSlot);
        }

        MC.interactionManager.interactBlock(
            player,
            Hand.MAIN_HAND,
            new BlockHitResult(centre, Direction.UP, below, false)
        );
        lastPlaceTick = tick;
    }

    private int findBlockSlot(ClientPlayerEntity player) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.getItem() instanceof BlockItem) {
                return slot;
            }
        }
        return -1;
    }
}
