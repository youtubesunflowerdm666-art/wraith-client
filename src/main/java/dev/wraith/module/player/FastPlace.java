package dev.wraith.module.player;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;

/**
 * Removes the four-tick block place cooldown. The client cooldown is a local
 * rate limit, not a server one; clearing it means every right-click resolves,
 * still one placement per tick.
 */
public final class FastPlace extends Module {
    public FastPlace() {
        super("FastPlace", "Player");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (!(player.getMainHandStack().getItem() instanceof BlockItem blockItem)) {
            return;
        }
        var itemKey = blockItem.getRegistryEntry().getKey().orElseThrow().getValue();
        player.getItemCooldownManager().remove(itemKey);
    }
}
