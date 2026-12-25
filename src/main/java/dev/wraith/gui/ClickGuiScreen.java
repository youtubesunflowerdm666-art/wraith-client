package dev.wraith.gui;

import dev.wraith.WraithClient;
import dev.wraith.module.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Wraith module panel. Left click toggles a module, right click arms a bind,
 * Escape closes.
 */
public final class ClickGuiScreen extends Screen {
    private static final int ACCENT = 0xFFB388FF;
    private static final int ACCENT_DIM = 0xFF5C4A87;
    private static final int BG = 0xF0100E1A;
    private static final int HEADER = 0xF0181428;
    private static final int TILE = 0xFF1A1626;
    private static final int TILE_ON = 0xFF2B2040;
    private static final int TEXT = 0xFFE6E1F5;
    private static final int DIM = 0xFF8A83A0;
    private static final int PAD = 14;
    private static final int HEADER_H = 52;
    private static final int ROW_H = 22;
    private static final int ROW_GAP = 5;
    private static final int FOOTER_H = 26;
    private static final int COLUMNS = 2;

    private final List<Row> rows = new ArrayList<>();
    private Module binding;
    private int left;
    private int top;
    private int panelW;
    private int panelH;

    public ClickGuiScreen() {
        super(Text.literal("Wraith"));
    }

    @Override
    protected void init() {
        List<Module> modules = WraithClient.get().modules().all();
        int rowCount = (modules.size() + COLUMNS - 1) / COLUMNS;
        panelW = Math.min(500, width - 40);
        int columnW = (panelW - PAD * (COLUMNS + 1)) / COLUMNS;
        panelH = HEADER_H + rowCount * (ROW_H + ROW_GAP) + FOOTER_H;
        left = (width - panelW) / 2;
        top = Math.max(10, (height - panelH) / 2);

        rows.clear();
        for (int i = 0; i < modules.size(); i++) {
            int column = i % COLUMNS;
            int row = i / COLUMNS;
            int x = left + PAD + column * (columnW + PAD);
            int y = top + HEADER_H + row * (ROW_H + ROW_GAP);
            rows.add(new Row(x, y, columnW, ROW_H, modules.get(i)));
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x8A000000);
        context.fill(left, top, left + panelW, top + panelH, BG);
        context.fill(left, top, left + panelW, top + HEADER_H - 8, HEADER);
        context.fill(left, top + HEADER_H - 9, left + panelW, top + HEADER_H - 8, ACCENT);

        context.drawTextWithShadow(textRenderer, "WRAITH", left + PAD, top + 12, ACCENT);
        context.drawTextWithShadow(textRenderer, "v" + WraithClient.VERSION + " · 1.21.11",
            left + PAD, top + 26, DIM);
        String hint = binding == null ? "RSHIFT" : "PRESS A KEY";
        context.drawTextWithShadow(textRenderer, hint,
            left + panelW - PAD - textRenderer.getWidth(hint), top + 14, binding == null ? DIM : ACCENT);

        for (Row row : rows) {
            Module module = row.module;
            boolean on = module.enabled();
            boolean hovered = mouseX >= row.x && mouseX < row.x + row.w
                && mouseY >= row.y && mouseY < row.y + row.h;

            context.fill(row.x, row.y, row.x + row.w, row.y + row.h, on ? TILE_ON : TILE);
            if (on) {
                context.fill(row.x, row.y, row.x + 2, row.y + row.h, ACCENT);
            }
            if (hovered) {
                context.fill(row.x, row.y, row.x + row.w, row.y + 1, ACCENT_DIM);
            }

            context.drawTextWithShadow(textRenderer, module.name(), row.x + 9, row.y + 7,
                on ? TEXT : DIM);

            String bind = binding == module ? "[...]" : module.keyLabel();
            int bindX = row.x + row.w - 8 - textRenderer.getWidth(bind);
            context.drawTextWithShadow(textRenderer, bind, bindX, row.y + 7,
                binding == module || on ? ACCENT : DIM);
            String category = module.category();
            context.drawTextWithShadow(textRenderer, category,
                bindX - 8 - textRenderer.getWidth(category), row.y + 7, 0x66FFFFFF);
        }

        context.drawTextWithShadow(textRenderer, "LMB toggle · RMB bind · ESC close",
            left + PAD, top + panelH - 18, DIM);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (super.mouseClicked(click, doubled)) {
            return true;
        }
        for (Row row : rows) {
            if (click.x() < row.x || click.x() >= row.x + row.w
                || click.y() < row.y || click.y() >= row.y + row.h) {
                continue;
            }
            if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                row.module.toggle();
            } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                binding = row.module;
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.getKeycode();
        if (binding != null) {
            binding.setKey(key == GLFW.GLFW_KEY_ESCAPE ? -1 : key);
            binding = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT || key == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private record Row(int x, int y, int w, int h, Module module) {
    }
}
