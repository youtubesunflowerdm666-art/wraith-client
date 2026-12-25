package dev.wraith.module.player;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Equips the best armor piece for each equipment slot from the inventory.
 * Armor value comes from item attribute modifiers, not the removed ArmorItem.
 */
public final class AutoArmor extends Module {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final long MIN_INTERVAL_MS = 120L;

    private long lastSwapMs;

    public AutoArmor() {
        super("AutoArmor", "Player");
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        long now = System.currentTimeMillis();
        if (now - lastSwapMs < MIN_INTERVAL_MS || player.currentScreenHandler == null) {
            return;
        }

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            double equipped = protection(player.getEquippedStack(slot), slot);
            int bestSlot = -1;
            double bestValue = equipped;

            for (int index = 0; index < 36; index++) {
                ItemStack candidate = player.getInventory().getStack(index);
                if (!isArmorForSlot(candidate, slot)) {
                    continue;
                }
                double value = protection(candidate, slot);
                if (value > bestValue) {
                    bestValue = value;
                    bestSlot = index;
                }
            }

            if (bestSlot < 0) {
                continue;
            }

            int screenSlot = bestSlot < 9 ? bestSlot + 36 : bestSlot;
            MC.interactionManager.clickSlot(
                player.currentScreenHandler.syncId,
                screenSlot,
                0,
                SlotActionType.QUICK_MOVE,
                player
            );
            lastSwapMs = now;
            return;
        }
    }

    private static boolean isArmorForSlot(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) {
            return false;
        }
        boolean[] hasArmor = { false };
        stack.applyAttributeModifiers(slot, (attribute, modifier) -> {
            if (attribute == EntityAttributes.ARMOR || attribute == EntityAttributes.ARMOR_TOUGHNESS) {
                hasArmor[0] = true;
            }
        });
        return hasArmor[0];
    }

    private static double protection(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) {
            return 0.0D;
        }
        double[] total = { 0.0D };
        stack.applyAttributeModifiers(slot, (attribute, modifier) -> {
            if (attribute == EntityAttributes.ARMOR) {
                total[0] += modifier.value();
            } else if (attribute == EntityAttributes.ARMOR_TOUGHNESS) {
                total[0] += modifier.value() * 0.5D;
            }
        });
        return total[0];
    }
}
