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
    private static final int ACCENT_DIM = 0xFF5C4A87;
    private static final int TEXT = 0xFFE6E1F5;
    private static final int BG = 0xB0100E1A;
    private static final int ROW_H = 12;
    private static final int HEADER_H = 13;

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

        int maxW = client.textRenderer.getWidth("WRAITH");
        for (Module module : active) {
            maxW = Math.max(maxW, client.textRenderer.getWidth(module.name()));
        }
        int panelW = maxW + 18;
        int panelH = HEADER_H + active.size() * ROW_H + 3;
        int right = client.getWindow().getScaledWidth() - 3;
        int left = right - panelW;
        int top = 4;

        context.fill(left, top, right, top + panelH, BG);
        context.fill(left, top, left + 2, top + panelH, ACCENT);
        context.fill(left, top, right, top + 1, ACCENT_DIM);
        context.drawTextWithShadow(client.textRenderer, "WRAITH", left + 8, top + 3, ACCENT);

        int y = top + HEADER_H;
        for (Module module : active) {
            context.drawTextWithShadow(client.textRenderer, module.name(), left + 8, y + 1, TEXT);
            y += ROW_H;
        }
    }
}
