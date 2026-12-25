package dev.wraith.module.player;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Keeps a totem in the offhand, shaped like a hand doing it.
 *
 * The packet itself is identical to pressing F on a hotbar slot (a SWAP click
 * with button 40), which is what a human sends, so the only thing left to
 * disguise is the timing:
 *
 *   - a 110-340 ms reaction window after the offhand empties
 *   - a 320-780 ms cooldown between swaps
 *   - a 1-in-14 fumble that costs an extra 180-520 ms
 *   - slot memory: the same hotbar slot is used ~85% of the time when it
 *     still holds a totem
 */
public final class AutoTotem extends Module {
    private static final long REACTION_MIN_MS = 110L;
    private static final long REACTION_MAX_MS = 340L;
    private static final long COOLDOWN_MIN_MS = 320L;
    private static final long COOLDOWN_MAX_MS = 780L;
    private static final long FUMBLE_MIN_MS = 180L;
    private static final long FUMBLE_MAX_MS = 520L;

    private long readyAtMs;
    private long lastSwapMs;
    private int preferredSlot = -1;
    private boolean fumbling;

    public AutoTotem() {
        super("AutoTotem", "Player");
    }

    @Override
    protected void onEnable() {
        readyAtMs = 0L;
        lastSwapMs = 0L;
        preferredSlot = -1;
        fumbling = false;
    }

    @Override
    protected void onDisable() {
        readyAtMs = 0L;
        fumbling = false;
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        long now = System.currentTimeMillis();

        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            readyAtMs = 0L;
            fumbling = false;
            return;
        }
        if (MC.currentScreen != null) {
            return;
        }
        if (readyAtMs == 0L) {
            readyAtMs = now + jitter(REACTION_MIN_MS, REACTION_MAX_MS);
            return;
        }
        if (now < readyAtMs) {
            return;
        }
        if (now - lastSwapMs < jitter(COOLDOWN_MIN_MS, COOLDOWN_MAX_MS)) {
            return;
        }
        if (player.currentScreenHandler == null
            || !player.currentScreenHandler.getCursorStack().isEmpty()) {
            return;
        }
        if (!fumbling && ThreadLocalRandom.current().nextInt(14) == 0) {
            fumbling = true;
            readyAtMs = now + jitter(FUMBLE_MIN_MS, FUMBLE_MAX_MS);
            return;
        }
        fumbling = false;

        int slot = pickTotemSlot(player);
        if (slot < 0) {
            readyAtMs = 0L;
            return;
        }

        int screenSlot = slot < 9 ? slot + 36 : slot;
        // Button 40 is the offhand slot for a SWAP click; 0-8 would move the
        // totem into a hotbar slot instead of the offhand.
        MC.interactionManager.clickSlot(
            player.currentScreenHandler.syncId,
            screenSlot,
            40,
            SlotActionType.SWAP,
            player
        );
        lastSwapMs = now;
        readyAtMs = 0L;
        preferredSlot = slot;
    }

    private int pickTotemSlot(ClientPlayerEntity player) {
        if (preferredSlot >= 0
            && preferredSlot < 36
            && player.getInventory().getStack(preferredSlot).isOf(Items.TOTEM_OF_UNDYING)
            && ThreadLocalRandom.current().nextInt(100) < 85) {
            return preferredSlot;
        }

        int found = -1;
        int seen = 0;
        for (int slot = 0; slot < 36; slot++) {
            if (!player.getInventory().getStack(slot).isOf(Items.TOTEM_OF_UNDYING)) {
                continue;
            }
            seen++;
            if (ThreadLocalRandom.current().nextInt(seen) == 0) {
                found = slot;
            }
        }
        return found;
    }

    private static long jitter(long min, long max) {
        return min + (long) (ThreadLocalRandom.current().nextDouble() * (max - min));
    }
}
