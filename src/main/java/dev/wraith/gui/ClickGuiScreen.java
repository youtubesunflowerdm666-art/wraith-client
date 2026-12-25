package dev.wraith.gui;

import dev.wraith.WraithClient;
import dev.wraith.config.Config;
import dev.wraith.config.Settings;
import dev.wraith.module.Module;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Floating category windows in the Wurst style: draggable title bars,
 * collapsible bodies, scrollable rows, inline settings (checkbox rows and
 * sliders) under each module. Window layout persists per category.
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
    private static final int TEXT_SOFT = 0xFFC9C2E0;
    private static final int BORDER = 0x33B388FF;
    private static final int CHECK_OFF = 0xFF4A4166;
    private static final int CHECK_FILL = 0xFF16131F;
    private static final int TRACK_BG = 0xFF171326;
    private static final int TRACK_FILL = 0x66B388FF;
    private static final int TRACK_FILL_HOVER = 0x88B388FF;
    private static final int SHADOW = 0x55000000;

    private static final int WIN_W = 184;
    private static final int TITLE_H = 20;
    private static final int ROW_H = 20;
    private static final int SET_H = 18;
    private static final int BODY_PAD = 2;
    private static final int SCROLLBAR_W = 3;
    private static final String[] CATEGORY_ORDER = {"Combat", "Movement", "Player", "World", "Render"};

    private final List<Win> windows = new ArrayList<>();
    private Win dragging;
    private double dragOffsetX;
    private double dragOffsetY;
    private Module binding;
    private Entry sliderEntry;
    private int sliderLeft;
    private int sliderWidth;

    public ClickGuiScreen() {
        super(Text.literal("Wraith"));
    }

    @Override
    protected void init() {
        windows.clear();
        dragging = null;
        binding = null;
        sliderEntry = null;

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
            int defY = 26 + (index / columns) * 30 + (index % columns) * 6;
            int x = config.getInt("ui." + category + ".x", defX);
            int y = config.getInt("ui." + category + ".y", defY);
            boolean collapsed = config.getBool("ui." + category + ".collapsed", false);
            Win win = new Win(category, entry.getValue(), clampX(x), clampY(y), collapsed);
            relayout(win);
            windows.add(win);
            index++;
        }
    }

    private int clampX(int x) {
        return MathHelper.clamp(x, 0, Math.max(0, width - WIN_W));
    }

    private int clampY(int y) {
        return MathHelper.clamp(y, 0, Math.max(0, height - TITLE_H));
    }

    /** Rebuilds the row list: each module row followed by its settings when expanded. */
    private void relayout(Win win) {
        win.entries.clear();
        int y = 0;
        for (Module module : win.mods) {
            win.entries.add(new Entry(y, module, null));
            y += ROW_H;
            if (win.expanded.contains(module.name())) {
                for (Settings.Setting setting : Settings.of(module.name())) {
                    win.entries.add(new Entry(y, module, setting));
                    y += SET_H;
                }
                y += 2;
            }
        }
        win.contentH = y + BODY_PAD * 2;
    }

    private int bodyHeight(Win win) {
        if (win.collapsed) {
            return 0;
        }
        int max = Math.max(ROW_H, height - win.y - TITLE_H - 22);
        return Math.min(win.contentH, max);
    }

    private int maxScroll(Win win) {
        return Math.max(0, win.contentH - bodyHeight(win));
    }

    private int clampedScroll(Win win) {
        win.scroll = MathHelper.clamp(win.scroll, 0, maxScroll(win));
        return win.scroll;
    }

    private boolean hasScrollbar(Win win) {
        return maxScroll(win) > 0;
    }

    private int rowRight(Win win) {
        return win.x + WIN_W - (hasScrollbar(win) ? SCROLLBAR_W + 4 : 6);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x78000000);

        int brandW = textRenderer.getWidth("WRAITH") + textRenderer.getWidth(" v" + WraithClient.VERSION) + 20;
        context.fill(6, 5, 6 + brandW, 21, 0xB0100E1A);
        context.fill(6, 5, 8, 21, ACCENT);
        context.drawTextWithShadow(textRenderer, "WRAITH", 12, 9, ACCENT);
        context.drawTextWithShadow(textRenderer, " v" + WraithClient.VERSION,
            12 + textRenderer.getWidth("WRAITH"), 9, TEXT_OFF);

        for (Win win : windows) {
            renderWindow(context, win, mouseX, mouseY);
        }

        String hint = binding != null
            ? "PRESS A KEY - ESC to clear"
            : "LMB toggle/drag | RMB bind/reset | > settings | [-] collapse | ESC close";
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
        context.fill(win.x, win.y, win.x + WIN_W, win.y + 1, 0x22FFFFFF);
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
        int right = rowRight(win);
        Config config = WraithClient.get().config();

        context.enableScissor(win.x + 1, bodyTop, win.x + WIN_W - 1, bodyTop + bodyH);
        for (Entry entry : win.entries) {
            int rowTop = bodyTop + BODY_PAD + entry.y - scroll;
            int rowH = entry.setting == null ? ROW_H : SET_H;
            if (rowTop + rowH <= bodyTop || rowTop >= bodyTop + bodyH) {
                continue;
            }
            boolean hovered = mouseX >= win.x + 1 && mouseX < right
                && mouseY >= rowTop && mouseY < rowTop + rowH
                && mouseY >= bodyTop && mouseY < bodyTop + bodyH;

            if (entry.setting == null) {
                renderModuleRow(context, win, entry, rowTop, right, hovered, config);
            } else if (entry.setting.toggle()) {
                renderToggleRow(context, win, entry.setting, rowTop, right, hovered, config);
            } else {
                renderSliderRow(context, win, entry.setting, rowTop, right, hovered, config);
            }
        }
        context.disableScissor();

        if (hasScrollbar(win)) {
            int trackX = win.x + WIN_W - SCROLLBAR_W - 2;
            context.fill(trackX, bodyTop + 2, trackX + SCROLLBAR_W, bodyTop + bodyH - 2, 0x33FFFFFF);
            int trackH = bodyH - 4;
            int max = maxScroll(win);
            int thumbH = Math.max(10, (int) ((long) trackH * bodyH / win.contentH));
            int thumbY = bodyTop + 2 + (int) ((long) (trackH - thumbH) * scroll / max);
            context.fill(trackX, thumbY, trackX + SCROLLBAR_W, thumbY + thumbH, ACCENT);
        }
    }

    private void renderModuleRow(DrawContext context, Win win, Entry entry, int rowTop, int right,
                                 boolean hovered, Config config) {
        Module module = entry.module;
        boolean on = module.enabled();
        if (hovered) {
            context.fill(win.x + 1, rowTop, right, rowTop + ROW_H, ROW_HOVER);
        } else if (on) {
            context.fill(win.x + 1, rowTop, right, rowTop + ROW_H, ROW_ON);
        }

        int cbX = win.x + 8;
        int cbY = rowTop + (ROW_H - 11) / 2;
        drawCheck(context, cbX, cbY, 11, on);

        context.drawTextWithShadow(textRenderer, module.name(), win.x + 25, rowTop + 6,
            on ? ACCENT : TEXT_OFF);

        boolean hasSettings = !Settings.of(module.name()).isEmpty();
        String bind = module == binding ? "[...]" : (module.key() > 0 ? module.keyLabel() : "");
        if (!bind.isEmpty()) {
            int bx = right - (hasSettings ? 13 : 0) - 4 - textRenderer.getWidth(bind);
            context.drawTextWithShadow(textRenderer, bind, bx, rowTop + 6,
                module == binding ? ACCENT : (on ? TEXT_ON : TEXT_OFF));
        }
        if (hasSettings) {
            boolean open = win.expanded.contains(module.name());
            String chevron = open ? "v" : ">";
            context.drawTextWithShadow(textRenderer, chevron, right - 10, rowTop + 6,
                open || hovered ? ACCENT : TEXT_OFF);
        }
    }

    private void renderToggleRow(DrawContext context, Win win, Settings.Setting setting, int rowTop,
                                 int right, boolean hovered, Config config) {
        if (hovered) {
            context.fill(win.x + 14, rowTop, right, rowTop + SET_H, 0x16FFFFFF);
        }
        boolean value = setting.readBool(config);
        context.drawTextWithShadow(textRenderer, setting.label(), win.x + 26, rowTop + 5, TEXT_SOFT);
        drawCheck(context, right - 15, rowTop + (SET_H - 10) / 2, 10, value);
    }

    private void renderSliderRow(DrawContext context, Win win, Settings.Setting setting, int rowTop,
                                 int right, boolean hovered, Config config) {
        int x1 = win.x + 18;
        int x2 = right - 2;
        int y1 = rowTop + 3;
        int y2 = rowTop + SET_H - 3;
        double value = setting.read(config);
        double fraction = setting.fraction(setting.snap(value));

        context.fill(x1, y1, x2, y2, TRACK_BG);
        int filled = x1 + (int) Math.round((x2 - x1) * fraction);
        if (filled > x1) {
            context.fill(x1, y1, filled, y2, hovered ? TRACK_FILL_HOVER : TRACK_FILL);
            context.fill(filled - 1, y1, filled, y2, ACCENT);
        }
        context.drawTextWithShadow(textRenderer, setting.label(), x1 + 5, rowTop + 5, TEXT_SOFT);
        String text = setting.format(value);
        context.drawTextWithShadow(textRenderer, text, x2 - 5 - textRenderer.getWidth(text), rowTop + 5, ACCENT);
    }

    private void drawCheck(DrawContext context, int x, int y, int size, boolean on) {
        int border = on ? ACCENT : CHECK_OFF;
        context.fill(x, y, x + size, y + 1, border);
        context.fill(x, y + size - 1, x + size, y + size, border);
        context.fill(x, y, x + 1, y + size, border);
        context.fill(x + size - 1, y, x + size, y + size, border);
        context.fill(x + 1, y + 1, x + size - 1, y + size - 1, on ? ACCENT : CHECK_FILL);
    }

    private Entry entryAt(Win win, double my) {
        int bodyTop = win.y + TITLE_H;
        int rel = (int) (my - bodyTop - BODY_PAD + clampedScroll(win));
        for (Entry entry : win.entries) {
            int rowH = entry.setting == null ? ROW_H : SET_H;
            if (rel >= entry.y && rel < entry.y + rowH) {
                return entry;
            }
        }
        return null;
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
            Entry entry = entryAt(win, my);
            if (entry == null) {
                return true;
            }
            Config config = WraithClient.get().config();
            if (entry.setting == null) {
                Module module = entry.module;
                boolean hasSettings = !Settings.of(module.name()).isEmpty();
                if (hasSettings && mx >= rowRight(win) - 12 && click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    if (!win.expanded.remove(module.name())) {
                        win.expanded.add(module.name());
                    }
                    relayout(win);
                    win.scroll = MathHelper.clamp(win.scroll, 0, maxScroll(win));
                } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    module.toggle();
                } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    binding = module;
                }
            } else {
                Settings.Setting setting = entry.setting;
                if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    setting.reset(config);
                } else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    if (setting.toggle()) {
                        setting.write(config, setting.readBool(config) ? 0.0D : 1.0D);
                    } else {
                        sliderEntry = entry;
                        sliderLeft = win.x + 18;
                        sliderWidth = Math.max(1, rowRight(win) - 2 - sliderLeft);
                        applySlider(mx);
                    }
                }
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void applySlider(double mouseX) {
        if (sliderEntry == null) {
            return;
        }
        Settings.Setting setting = sliderEntry.setting;
        double fraction = MathHelper.clamp((mouseX - sliderLeft) / sliderWidth, 0.0D, 1.0D);
        double value = setting.snap(setting.min() + fraction * (setting.max() - setting.min()));
        setting.writeQuiet(WraithClient.get().config(), value);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (sliderEntry != null) {
            applySlider(click.x());
            return true;
        }
        if (dragging != null) {
            dragging.x = clampX((int) Math.round(click.x() - dragOffsetX));
            dragging.y = clampY((int) Math.round(click.y() - dragOffsetY));
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (sliderEntry != null) {
            WraithClient.get().config().save();
            sliderEntry = null;
            return true;
        }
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

    private record Entry(int y, Module module, Settings.Setting setting) {
    }

    private static final class Win {
        private final String name;
        private final List<Module> mods;
        private final Set<String> expanded = new HashSet<>();
        private final List<Entry> entries = new ArrayList<>();
        private int x;
        private int y;
        private boolean collapsed;
        private int scroll;
        private int contentH = ROW_H + BODY_PAD * 2;

        private Win(String name, List<Module> mods, int x, int y, boolean collapsed) {
            this.name = name;
            this.mods = mods;
            this.x = x;
            this.y = y;
            this.collapsed = collapsed;
        }
    }
}
