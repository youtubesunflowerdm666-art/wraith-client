package dev.wraith.module;

import dev.wraith.WraithClient;
import dev.wraith.config.Config;
import dev.wraith.util.KeyNames;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;

public abstract class Module {
    protected static final MinecraftClient MC = MinecraftClient.getInstance();

    private final String name;
    private final String category;
    private boolean enabled;
    private int key = -1;

    protected Module(String name, String category) {
        this.name = name;
        this.category = category;
    }

    public final String name() {
        return name;
    }

    public final String category() {
        return category;
    }

    public final boolean enabled() {
        return enabled;
    }

    public final int key() {
        return key;
    }

    public final String keyLabel() {
        return KeyNames.of(key);
    }

    public final void setKey(int key) {
        this.key = key;
        cfg().set("key." + name, key);
    }

    /** Load path: sets the bind without rewriting the config file. */
    public final void restoreKey(int key) {
        this.key = key;
    }

    public final void setEnabled(boolean state) {
        if (state == enabled) {
            return;
        }
        enabled = state;
        if (state) {
            onEnable();
        } else {
            onDisable();
        }
        cfg().set("module." + name, state);
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    public final void tick() {
        if (!enabled) {
            return;
        }
        ClientPlayerEntity player = MC.player;
        if (player == null || !player.isAlive()) {
            return;
        }
        onTick(player);
    }

    protected void onEnable() {
    }

    protected void onDisable() {
    }

    protected abstract void onTick(ClientPlayerEntity player);

    protected static Config cfg() {
        return WraithClient.get().config();
    }
}
