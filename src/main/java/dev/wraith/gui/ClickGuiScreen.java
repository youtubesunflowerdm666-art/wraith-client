package dev.wraith.gui;

import dev.wraith.WraithClient;
import dev.wraith.config.Config;
import dev.wraith.module.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Floating category windows in the Wurst style: draggable title bars,
 * collapsible bodies, scrollable module rows, checkbox rows. Position and
 * collapsed state persist per category.
 */
public final class ClickGuiScreen extends Screen {
    private static final int ACCENT = 0xFFB388FF;
    private static final int ACCENT_DIM = 0xFF5C4A87;
    private static final int TITLE_BG = 0xFF2A2144;
    private static final int WIN_BG = 0xF2120F1E;
    private static final int ROW_ON = 0x1FB388FF;
    private static final int ROW_HOVER = 0x33B388FF;
    private static final int TEXT_ON = 0xFFF2EEFF;
    private static final int TEXT_OFF = 0xFF8A83A0;
    private static final int BORDER = 0x33B388FF;
    private static final int CHECK_OFF = 0xFF4A4166;
    private static final int CHECK_FILL = 0xFF16131F;
    private static final int SHADOW = 0x55000000;

    private static final int WIN_W = 176;
    private static final int TITLE_H = 20;
    private static final int ROW_H = 20;
    private static final int BODY_PAD = 2;
    private static final int SCROLLBAR_W = 3;
    private static final String[] CATEGORY_ORDER = {"Combat", "Movement", "Player", "World", "Render"};

    private final List<Win> windows = new ArrayList<>();
    private Win dragging;
    private double dragOffsetX;
    private double dragOffsetY;
    private Module binding;

    public ClickGuiScreen() {
        super(Text.literal("Wraith"));
    }

    @Override
    protected void init() {
        windows.clear();
        dragging = null;
        binding = null;

        Map<String, List<Module>> groups = new LinkedHashMap<>();
        for (String category : CATEGORY_ORDER) {
            groups.put(category, new ArrayList<>());
        }
        for (Module module : WraithClient.get().modules().all()) {
            groups.computeIfAbsent(module.category(), key -> new ArrayList<>()).add(module);
        }

        Config config = WraithClient.get().config();
        int columns = Math.max(1, Math.min(3, (width - 12) / (WIN_W + 8)));
        int index = 0;
        for (Map.Entry<String, List<Module>> entry : groups.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            String category = entry.getKey();
            int defX = 10 + (index % columns) * (WIN_W + 8);
            int defY = 24 + (index / columns) * 30 + (index % columns) * 6;
            int x = config.getInt("ui." + category + ".x", defX);
            int y = config.getInt("ui." + category + ".y", defY);
            boolean collapsed = config.getBool("ui." + category + ".collapsed", false);
            windows.add(new Win(category, entry.getValue(), clampX(x), clampY(y), collapsed));
            index++;
        }
    }

    private int clampX(int x) {
        return MathHelper.clamp(x, 0, Math.max(0, width - WIN_W));
    }

    private int clampY(int y) {
        return MathHelper.clamp(y, 0, Math.max(0, height - TITLE_H));
    }

    private int contentHeight(Win win) {
        return win.mods.size() * ROW_H + BODY_PAD * 2;
    }

    private int bodyHeight(Win win) {
        if (win.collapsed) {
            return 0;
        }
        int max = Math.max(ROW_H, height - win.y - TITLE_H - 22);
        return Math.min(contentHeight(win), max);
    }

    private int maxScroll(Win win) {
        return Math.max(0, contentHeight(win) - bodyHeight(win));
    }

    private int clampedScroll(Win win) {
        win.scroll = MathHelper.clamp(win.scroll, 0, maxScroll(win));
        return win.scroll;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x70000000);

        context.drawTextWithShadow(textRenderer, "WRAITH", 10, 8, ACCENT);
        context.drawTextWithShadow(textRenderer, "v" + WraithClient.VERSION + " · 1.21.11",
            10 + textRenderer.getWidth("WRAITH") + 8, 9, TEXT_OFF);

        for (Win win : windows) {
            renderWindow(context, win, mouseX, mouseY);
        }

        String hint = binding != null
            ? "PRESS A KEY - ESC to clear"
            : "LMB toggle | RMB bind | drag title | [-] collapse | scroll | ESC close";
        int hintW = textRenderer.getWidth(hint);
        context.fill((width - hintW) / 2 - 6, height - 19, (width + hintW) / 2 + 6, height - 4, 0xB0100E1A);
        context.drawTextWithShadow(textRenderer, hint, (width - hintW) / 2, height - 15,
            binding != null ? ACCENT : TEXT_OFF);

        super.render(context, mouseX, mouseY, delta);
    }

    private void renderWindow(DrawContext context, Win win, int mouseX, int mouseY) {
        int bodyH = bodyHeight(win);
        int totalH = TITLE_H + bodyH;

        context.fill(win.x + 2, win.y + 2, win.x + WIN_W + 2, win.y + totalH + 2, SHADOW);
        context.fill(win.x, win.y, win.x + WIN_W, win.y + TITLE_H, TITLE_BG);
        context.fill(win.x, win.y + TITLE_H - 1, win.x + WIN_W, win.y + TITLE_H, ACCENT);
        context.drawTextWithShadow(textRenderer, win.name, win.x + 8, win.y + 6, TEXT_ON);

        int toggleX = win.x + WIN_W - 18;
        context.fill(toggleX, win.y + 4, toggleX + 12, win.y + TITLE_H - 4, 0x55000000);
        context.drawTextWithShadow(textRenderer, win.collapsed ? "+" : "-",
            toggleX + (12 - textRenderer.getWidth("+")) / 2, win.y + 6, ACCENT);

        if (win.collapsed) {
            return;
        }
        int bodyTop = win.y + TITLE_H;
        context.fill(win.x, bodyTop, win.x + WIN_W, bodyTop + bodyH, WIN_BG);
        context.fill(win.x, bodyTop, win.x + 1, bodyTop + bodyH, BORDER);
        context.fill(win.x + WIN_W - 1, bodyTop, win.x + WIN_W, bodyTop + bodyH, BORDER);
        context.fill(win.x, bodyTop + bodyH - 1, win.x + WIN_W, bodyTop + bodyH, BORDER);

        int scroll = clampedScroll(win);
        boolean scrollbar = maxScroll(win) > 0;
        int rowRight = win.x + WIN_W - (scrollbar ? SCROLLBAR_W + 4 : 6);

        context.enableScissor(win.x + 1, bodyTop, win.x + WIN_W - 1, bodyTop + bodyH);
        for (int i = 0; i < win.mods.size(); i++) {
            Module module = win.mods.get(i);
            int rowTop = bodyTop + BODY_PAD + i * ROW_H - scroll;
            if (rowTop + ROW_H <= bodyTop || rowTop >= bodyTop + bodyH) {
                continue;
            }
            boolean on = module.enabled();
            boolean hovered = mouseX >= win.x + 1 && mouseX < rowRight
                && mouseY >= rowTop && mouseY < rowTop + ROW_H
                && mouseY >= bodyTop && mouseY < bodyTop + bodyH;

            if (hovered) {
                context.fill(win.x + 1, rowTop, rowRight, rowTop + ROW_H, ROW_HOVER);
            } else if (on) {
                context.fill(win.x + 1, rowTop, rowRight, rowTop + ROW_H, ROW_ON);
            }

            int cbX = win.x + 8;
            int cbY = rowTop + (ROW_H - 11) / 2;
            int cbBorder = on ? ACCENT : CHECK_OFF;
            context.fill(cbX, cbY, cbX + 11, cbY + 1, cbBorder);
            context.fill(cbX, cbY + 10, cbX + 11, cbY + 11, cbBorder);
            context.fill(cbX, cbY, cbX + 1, cbY + 11, cbBorder);
            context.fill(cbX + 10, cbY, cbX + 11, cbY + 11, cbBorder);
            context.fill(cbX + 1, cbY + 1, cbX + 10, cbY + 10, on ? ACCENT : CHECK_FILL);

            context.drawTextWithShadow(textRenderer, module.name(), win.x + 25, rowTop + 6,
                on ? ACCENT : TEXT_OFF);

            String bind = module == binding ? "[...]" : (module.key() > 0 ? module.keyLabel() : "");
            if (!bind.isEmpty()) {
                int bx = rowRight - 4 - textRenderer.getWidth(bind);
                context.drawTextWithShadow(textRenderer, bind, bx, rowTop + 6,
                    module == binding ? ACCENT : (on ? TEXT_ON : TEXT_OFF));
            }
        }
        context.disableScissor();

        if (scrollbar) {
            int trackX = win.x + WIN_W - SCROLLBAR_W - 2;
            context.fill(trackX, bodyTop + 2, trackX + SCROLLBAR_W, bodyTop + bodyH - 2, 0x33FFFFFF);
            int trackH = bodyH - 4;
            int max = maxScroll(win);
            int thumbH = Math.max(10, (int) ((long) trackH * bodyH / contentHeight(win)));
            int thumbY = bodyTop + 2 + (int) ((long) (trackH - thumbH) * scroll / max);
            context.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + thumbH, ACCENT);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        if (binding != null) {
            return super.mouseClicked(click, doubled);
        }
        for (int i = windows.size() - 1; i >= 0; i--) {
            Win win = windows.get(i);
            int totalH = TITLE_H + bodyHeight(win);
            if (mx < win.x || mx >= win.x + WIN_W || my < win.y || my >= win.y + totalH) {
                continue;
            }
            windows.remove(i);
            windows.add(win);

            if (my < win.y + TITLE_H) {
                if (mx >= win.x + WIN_W - 20) {
                    win.collapsed = !win.collapsed;
                    win.scroll = 0;
                    WraithClient.get().config().set("ui." + win.name + ".collapsed", win.collapsed);
                } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    dragging = win;
                    dragOffsetX = mx - win.x;
                    dragOffsetY = my - win.y;
                }
                return true;
            }
            if (win.collapsed) {
                return true;
            }
            int bodyTop = win.y + TITLE_H;
            int rel = (int) (my - bodyTop - BODY_PAD + clampedScroll(win));
            int index = rel / ROW_H;
            if (index >= 0 && index < win.mods.size()) {
                Module module = win.mods.get(index);
                if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    module.toggle();
                } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    binding = module;
                }
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null) {
            dragging.x = clampX((int) Math.round(click.x() - dragOffsetX));
            dragging.y = clampY((int) Math.round(click.y() - dragOffsetY));
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            Config config = WraithClient.get().config();
            config.set("ui." + dragging.name + ".x", dragging.x);
            config.set("ui." + dragging.name + ".y", dragging.y);
            dragging = null;
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (int i = windows.size() - 1; i >= 0; i--) {
            Win win = windows.get(i);
            int bodyH = bodyHeight(win);
            if (mouseX >= win.x && mouseX < win.x + WIN_W
                && mouseY >= win.y + TITLE_H && mouseY < win.y + TITLE_H + bodyH) {
                int max = maxScroll(win);
                if (max > 0) {
                    win.scroll = MathHelper.clamp(
                        (int) Math.round(win.scroll - verticalAmount * ROW_H), 0, max);
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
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

    private static final class Win {
        private final String name;
        private final List<Module> mods;
        private int x;
        private int y;
        private boolean collapsed;
        private int scroll;

        private Win(String name, List<Module> mods, int x, int y, boolean collapsed) {
            this.name = name;
            this.mods = mods;
            this.x = x;
            this.y = y;
            this.collapsed = collapsed;
        }
    }
}
