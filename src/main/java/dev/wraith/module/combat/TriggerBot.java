package dev.wraith.module.combat;

import dev.wraith.WraithClient;
import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Attacks the entity under the crosshair after a short reaction window.
 *
 * The swing is gated on the vanilla attack cooldown, a randomised reaction
 * delay per newly tracked entity, and a CPS ceiling. No rotation is spoofed:
 * the crosshair is already on the target.
 */
public final class TriggerBot extends Module {
    private int ticks;
    private int trackedId = -1;
    private int armedAt;
    private long nextSwingMs;

    public TriggerBot() {
        super("TriggerBot", "Combat");
    }

    @Override
    protected void onEnable() {
        reset();
    }

    @Override
    protected void onDisable() {
        reset();
    }

    private void reset() {
        ticks = 0;
        trackedId = -1;
        armedAt = 0;
        nextSwingMs = 0L;
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        ticks++;
        if (MC.currentScreen != null) {
            trackedId = -1;
            return;
        }
        if (!(MC.crosshairTarget instanceof EntityHitResult hit)) {
            trackedId = -1;
            return;
        }

        Entity target = hit.getEntity();
        if (!(target instanceof LivingEntity living) || target == player || !living.isAlive()) {
            trackedId = -1;
            return;
        }
        if (cfg().getBool("trigger.playersOnly", true) && !(target instanceof PlayerEntity)) {
            trackedId = -1;
            return;
        }
        if (player.isUsingItem()) {
            return;
        }
        // Two attack paths on one tick is a wasted swing and an easy pattern.
        Module aura = WraithClient.get().module("KillAura");
        if (aura != null && aura.enabled()) {
            return;
        }

        double range = Math.min(cfg().getDouble("trigger.range", 3.0D), 3.0D);
        if (player.squaredDistanceTo(target) > range * range) {
            return;
        }

        if (target.getId() != trackedId) {
            trackedId = target.getId();
            armedAt = ticks + cfg().getInt("trigger.reactionTicks", 3)
                + ThreadLocalRandom.current().nextInt(2);
        }
        if (ticks < armedAt) {
            return;
        }
        if (player.getAttackCooldownProgress(0.0F) < 0.92F) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now < nextSwingMs) {
            return;
        }

        MC.interactionManager.attackEntity(player, target);
        player.swingHand(Hand.MAIN_HAND);
        int maxCps = Math.max(2, cfg().getInt("trigger.maxCps", 12));
        nextSwingMs = now + 1000L / maxCps;
    }
}
