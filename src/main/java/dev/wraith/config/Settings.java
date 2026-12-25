package dev.wraith.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * UI metadata for every module option: type, range, step and default.
 * Modules keep reading their values through Config; this registry only tells
 * the ClickGUI how to draw and edit them.
 */
public final class Settings {
    public record Setting(String key, String label, boolean toggle,
                          double min, double max, double step, double def, boolean integer) {
        public static Setting toggle(String key, String label, boolean def) {
            return new Setting(key, label, true, 0.0D, 0.0D, 0.0D, def ? 1.0D : 0.0D, false);
        }

        public static Setting decimal(String key, String label, double min, double max, double step, double def) {
            return new Setting(key, label, false, min, max, step, def, false);
        }

        public static Setting integer(String key, String label, int min, int max, int def) {
            return new Setting(key, label, false, min, max, 1.0D, def, true);
        }

        public double read(Config config) {
            if (toggle) {
                return config.getBool(key, def >= 0.5D) ? 1.0D : 0.0D;
            }
            return config.getDouble(key, def);
        }

        public boolean readBool(Config config) {
            return read(config) >= 0.5D;
        }

        public void write(Config config, double value) {
            if (toggle) {
                config.set(key, value >= 0.5D);
            } else if (integer) {
                config.set(key, (int) Math.round(value));
            } else {
                config.set(key, Math.round(value * 10000.0D) / 10000.0D);
            }
        }

        public void writeQuiet(Config config, double value) {
            if (integer) {
                config.setQuiet(key, (int) Math.round(value));
            } else {
                config.setQuiet(key, Math.round(value * 10000.0D) / 10000.0D);
            }
        }

        public void reset(Config config) {
            if (toggle) {
                config.set(key, def >= 0.5D);
            } else if (integer) {
                config.set(key, (int) Math.round(def));
            } else {
                config.set(key, def);
            }
        }

        public double snap(double value) {
            double clamped = Math.max(min, Math.min(max, value));
            if (integer) {
                return Math.round(clamped);
            }
            if (step > 0.0D) {
                clamped = Math.round(clamped / step) * step;
            }
            return Math.max(min, Math.min(max, clamped));
        }

        public double fraction(double value) {
            return max <= min ? 0.0D : Math.max(0.0D, Math.min(1.0D, (value - min) / (max - min)));
        }

        public String format(double value) {
            if (integer) {
                return String.valueOf((int) Math.round(value));
            }
            if (Math.abs(value - Math.rint(value)) < 1.0E-6D) {
                return String.valueOf((int) Math.rint(value));
            }
            int decimals = step >= 0.1D ? 1 : step >= 0.01D ? 2 : 3;
            return String.format(Locale.ROOT, "%." + decimals + "f", value);
        }
    }

    private static final Map<String, List<Setting>> BY_MODULE = new LinkedHashMap<>();

    static {
        BY_MODULE.put("KillAura", List.of(
            Setting.decimal("aura.range", "Range", 1.0D, 6.0D, 0.1D, 3.2D),
            Setting.toggle("aura.playersOnly", "Players only", true),
            Setting.toggle("aura.lineOfSight", "Line of sight", true),
            Setting.integer("aura.minCps", "Min CPS", 1, 20, 8),
            Setting.integer("aura.maxCps", "Max CPS", 1, 25, 13)));
        BY_MODULE.put("TriggerBot", List.of(
            Setting.decimal("trigger.range", "Range", 1.0D, 4.5D, 0.1D, 3.0D),
            Setting.toggle("trigger.playersOnly", "Players only", true),
            Setting.integer("trigger.reactionTicks", "Reaction ticks", 0, 20, 3),
            Setting.integer("trigger.maxCps", "Max CPS", 1, 20, 12)));
        BY_MODULE.put("Velocity", List.of(
            Setting.decimal("velocity.horizontal", "Horizontal", 0.0D, 1.0D, 0.05D, 0.0D),
            Setting.decimal("velocity.vertical", "Vertical", 0.0D, 1.0D, 0.05D, 0.0D)));
        BY_MODULE.put("Reach", List.of(
            Setting.decimal("reach.blocks", "Blocks", 3.0D, 4.5D, 0.1D, 3.6D)));
        BY_MODULE.put("ArmorBreaker", List.of(
            Setting.decimal("breaker.range", "Range", 1.0D, 3.0D, 0.1D, 3.0D),
            Setting.toggle("breaker.playersOnly", "Players only", true),
            Setting.integer("breaker.packetsPerTick", "Packets / tick", 1, 30, 8),
            Setting.toggle("breaker.swing", "Swing", true)));
        BY_MODULE.put("BowAimbot", List.of(
            Setting.decimal("bow.range", "Range", 8.0D, 128.0D, 1.0D, 48.0D),
            Setting.toggle("bow.playersOnly", "Players only", true),
            Setting.toggle("bow.lineOfSight", "Line of sight", true),
            Setting.toggle("bow.ballistic", "Ballistic", true),
            Setting.toggle("bow.autoUse", "Auto draw", true),
            Setting.integer("bow.releaseMargin", "Release margin", 0, 40, 3)));
        BY_MODULE.put("Fly", List.of(
            Setting.decimal("fly.speed", "Speed", 0.05D, 0.5D, 0.01D, 0.28D)));
        BY_MODULE.put("Speed", List.of(
            Setting.decimal("speed.perTick", "Per tick", 0.05D, 0.72D, 0.01D, 0.34D)));
        BY_MODULE.put("NoFall", List.of(
            Setting.decimal("nofall.maxFall", "Max fall", 0.0D, 20.0D, 0.5D, 3.0D)));
        BY_MODULE.put("Step", List.of(
            Setting.decimal("step.height", "Height", 0.5D, 1.25D, 0.05D, 1.0D)));
        BY_MODULE.put("Jesus", List.of(
            Setting.decimal("jesus.lift", "Lift", 0.01D, 0.2D, 0.005D, 0.045D)));
    }

    private Settings() {
    }

    public static List<Setting> of(String moduleName) {
        return BY_MODULE.getOrDefault(moduleName, List.of());
    }
}
