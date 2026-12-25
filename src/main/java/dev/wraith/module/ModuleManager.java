package dev.wraith.module;

import dev.wraith.WraithClient;
import dev.wraith.module.combat.ArmorBreaker;
import dev.wraith.module.combat.BowAimbot;
import dev.wraith.module.combat.KillAura;
import dev.wraith.module.combat.Reach;
import dev.wraith.module.combat.TriggerBot;
import dev.wraith.module.combat.Velocity;
import dev.wraith.module.movement.Fly;
import dev.wraith.module.movement.Jesus;
import dev.wraith.module.movement.NoFall;
import dev.wraith.module.movement.Speed;
import dev.wraith.module.movement.Sprint;
import dev.wraith.module.movement.Step;
import dev.wraith.module.player.AutoArmor;
import dev.wraith.module.player.AutoTotem;
import dev.wraith.module.player.FastPlace;
import dev.wraith.module.render.Fullbright;
import dev.wraith.module.world.Scaffold;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final Set<Integer> heldKeys = new HashSet<>();

    public void registerAll() {
        register(new KillAura());
        register(new TriggerBot());
        register(new Velocity());
        register(new Reach());
        register(new ArmorBreaker());
        register(new BowAimbot());

        register(new Fly());
        register(new Speed());
        register(new NoFall());
        register(new Step());
        register(new Jesus());
        register(new Sprint());

        register(new AutoTotem());
        register(new AutoArmor());
        register(new FastPlace());

        register(new Scaffold());
        register(new Fullbright());

        for (Module module : modules) {
            module.restoreKey(WraithClient.get().config().getInt("key." + module.name(), -1));
            if (WraithClient.get().config().getBool("module." + module.name(), false)) {
                module.setEnabled(true);
            }
        }
    }

    private void register(Module module) {
        modules.add(module);
    }

    public List<Module> all() {
        return List.copyOf(modules);
    }

    public Module byName(String name) {
        for (Module module : modules) {
            if (module.name().equalsIgnoreCase(name)) {
                return module;
            }
        }
        return null;
    }

    /**
     * Per-module binds are polled rather than registered as KeyBindings so the
     * bind can be reassigned at runtime from the module list. The held set keeps
     * one press from toggling the module every tick.
     */
    public void pollBinds(MinecraftClient client) {
        boolean interactive = client.currentScreen == null;
        for (Module module : modules) {
            int key = module.key();
            if (key <= 0) {
                continue;
            }
            boolean down = InputUtil.isKeyPressed(client.getWindow(), key);
            boolean was = heldKeys.contains(key);
            if (down && !was && interactive) {
                module.toggle();
            }
            if (down) {
                heldKeys.add(key);
            } else {
                heldKeys.remove(key);
            }
        }
    }

    public void tickAll() {
        for (Module module : modules) {
            module.tick();
        }
    }

    public void disableAll() {
        for (Module module : modules) {
            module.setEnabled(false);
        }
    }
}
