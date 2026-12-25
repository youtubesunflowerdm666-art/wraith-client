package dev.wraith.gui;

import dev.wraith.WraithClient;
import dev.wraith.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;

import java.util.ArrayList;
import java.util.List;

/** Active module list in the top-right corner of the HUD. */
public final class Hud {
    private static final int ACCENT = 0xFFB388FF;
    private static final int TEXT = 0xFFE6E1F5;

    private Hud() {
    }

    public static void render(DrawContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden) {
            return;
        }
        List<Module> active = new ArrayList<>();
        for (Module module : WraithClient.get().modules().all()) {
            if (module.enabled()) {
                active.add(module);
            }
        }
        if (active.isEmpty()) {
            return;
        }
        active.sort((a, b) -> Integer.compare(
            client.textRenderer.getWidth(b.name()), client.textRenderer.getWidth(a.name())));

        int width = client.getWindow().getScaledWidth();
        int y = 4;
        for (Module module : active) {
            String label = module.name();
            int w = client.textRenderer.getWidth(label) + 10;
            context.fill(width - w - 2, y, width - 2, y + 12, 0x90000000);
            context.fill(width - w - 2, y, width - w, y + 12, ACCENT);
            context.drawTextWithShadow(client.textRenderer, label, width - w + 4, y + 2, TEXT);
            y += 13;
        }
    }
}
