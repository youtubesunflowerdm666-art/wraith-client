package dev.wraith.mixin;

import dev.wraith.module.combat.Velocity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    /**
     * Velocity: the server owns the authoritative knockback. Rewriting the
     * packet only changes the local prediction, and marking the entity as
     * velocity-dirty keeps the corrected delta from being read as a rubber-band.
     */
    @Inject(method = "onEntityVelocityUpdate", at = @At("HEAD"), cancellable = true)
    private void wraith$velocity(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        Velocity module = Velocity.get();
        if (module == null || !module.enabled()) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || packet.getEntityId() != mc.player.getId()) {
            return;
        }
        Entity entity = mc.world.getEntityById(packet.getEntityId());
        if (entity == null) {
            return;
        }
        Vec3d velocity = packet.getVelocity();
        entity.setVelocity(
            velocity.x * module.horizontalFactor(),
            velocity.y * module.verticalFactor(),
            velocity.z * module.horizontalFactor()
        );
        entity.velocityDirty = true;
        ci.cancel();
    }
}
