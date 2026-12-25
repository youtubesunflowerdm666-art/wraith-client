package dev.wraith.module.combat;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.Hand;

import java.util.Comparator;

/**
 * Armor durability shredder.
 *
 * Vanilla 1.21.11 computes armor wear per damage event as max(1, amount / 4)
 * per equipped piece (LivingEntity#damageEquipment), and the server processes
 * every attack interact packet that passes the 3-block reach check
 * (ServerPlayNetworkHandler#onPlayerInteractEntity has no per-tick cap and no
 * cooldown rejection). So instead of one swing per cooldown window this fires
 * several attack packets per tick: every packet is its own damage event, and
 * every event costs each armor piece at least one durability point before the
 * Unbreaking roll.
 */
public final class ArmorBreaker extends Module {
    private static final double SERVER_REACH = 3.0D;
    private static final int HARD_PACKET_CEILING = 30;

    public ArmorBreaker() {
        super("ArmorBreaker", "Combat");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (MC.currentScreen != null || MC.getNetworkHandler() == null) {
            return;
        }
        double range = Math.min(cfg().getDouble("breaker.range", SERVER_REACH), SERVER_REACH);
        boolean playersOnly = cfg().getBool("breaker.playersOnly", true);

        LivingEntity target = select(player, range, playersOnly);
        if (target == null) {
            return;
        }

        int packets = Math.max(1,
            Math.min(cfg().getInt("breaker.packetsPerTick", 8), HARD_PACKET_CEILING));
        boolean sneaking = player.isSneaking();
        for (int i = 0; i < packets; i++) {
            MC.getNetworkHandler().sendPacket(PlayerInteractEntityC2SPacket.attack(target, sneaking));
        }
        if (cfg().getBool("breaker.swing", true)) {
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    private LivingEntity select(ClientPlayerEntity player, double range, boolean playersOnly) {
        double r2 = range * range;
        return MC.world.getEntitiesByClass(
                LivingEntity.class,
                player.getBoundingBox().expand(range),
                e -> e != player && e.isAlive() && (!playersOnly || e instanceof PlayerEntity))
            .stream()
            .filter(e -> player.squaredDistanceTo(e) <= r2)
            .min(Comparator.comparingDouble(player::squaredDistanceTo))
            .orElse(null);
    }
}
