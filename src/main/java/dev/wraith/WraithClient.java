package dev.wraith;

import dev.wraith.config.Config;
import dev.wraith.core.RotationManager;
import dev.wraith.gui.ClickGuiScreen;
import dev.wraith.gui.Hud;
import dev.wraith.module.Module;
import dev.wraith.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WraithClient implements ClientModInitializer {
    public static final String MOD_ID = "wraith";
    public static final String VERSION = "1.4.0";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    private static WraithClient instance;

    private final Config config = new Config();
    private final ModuleManager modules = new ModuleManager();
    private KeyBinding guiKey;

    public static WraithClient get() {
        return instance;
    }

    public Config config() {
        return config;
    }

    public ModuleManager modules() {
        return modules;
    }

    public Module module(String name) {
        return modules.byName(name);
    }

    @Override
    public void onInitializeClient() {
        instance = this;
        config.load();
        RotationManager.create(config);
        modules.registerAll();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "category"));
        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.wraith.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                RotationManager manager = RotationManager.get();
                if (manager != null) {
                    manager.release(null);
                }
                return;
            }
            while (guiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ClickGuiScreen());
                }
            }
            modules.pollBinds(client);
            modules.tickAll();
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context));

        LOG.info("Wraith armed");
    }
}
