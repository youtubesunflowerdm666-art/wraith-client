package dev.wraith.mixin;

import dev.wraith.core.RotationManager;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Swaps the queued silent rotation in for the duration of the movement packet
 * and restores the camera immediately after. The server sees the aim; the
 * local renderer never does.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Inject(method = "sendMovementPackets", at = @At("HEAD"))
    private void wraith$preSend(CallbackInfo ci) {
        RotationManager manager = RotationManager.get();
        if (manager != null) {
            manager.apply((ClientPlayerEntity) (Object) this);
        }
    }

    @Inject(method = "sendMovementPackets", at = @At("RETURN"))
    private void wraith$postSend(CallbackInfo ci) {
        RotationManager manager = RotationManager.get();
        if (manager != null) {
            manager.restore((ClientPlayerEntity) (Object) this);
        }
    }
}
