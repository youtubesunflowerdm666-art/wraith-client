package dev.wraith.module.render;

import dev.wraith.module.Module;
import net.minecraft.client.network.ClientPlayerEntity;

/** Pins the gamma option to its maximum while enabled and restores it after. */
public final class Fullbright extends Module {
    private static final double MAX_GAMMA = 16.0D;
    private double savedGamma = -1.0D;

    public Fullbright() {
        super("Fullbright", "Render");
    }

    @Override
    protected void onEnable() {
        savedGamma = MC.options.getGamma().getValue();
        MC.options.getGamma().setValue(MAX_GAMMA);
    }

    @Override
    protected void onDisable() {
        if (savedGamma >= 0.0D) {
            MC.options.getGamma().setValue(savedGamma);
        }
        savedGamma = -1.0D;
    }

    @Override
    protected void onTick(ClientPlayerEntity player) {
        if (MC.options.getGamma().getValue() < MAX_GAMMA) {
            MC.options.getGamma().setValue(MAX_GAMMA);
        }
    }
}
