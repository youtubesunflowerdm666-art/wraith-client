package dev.wraith.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.wraith.WraithClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Flat key/value store persisted to config/wraith.json on every mutation. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<String, Object> values = new LinkedHashMap<>();
    private Path file;

    public void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("wraith.json");
        if (!Files.exists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Map<?, ?> raw = GSON.fromJson(reader, Map.class);
            if (raw != null) {
                raw.forEach((k, v) -> values.put(String.valueOf(k), v));
            }
        } catch (IOException | JsonParseException e) {
            WraithClient.LOG.warn("config unreadable, starting clean", e);
            values.clear();
        }
    }

    public synchronized void save() {
        if (file == null) {
            return;
        }
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(values, writer);
        } catch (IOException e) {
            WraithClient.LOG.warn("config write failed", e);
        }
    }

    public boolean getBool(String key, boolean def) {
        Object v = values.get(key);
        return v instanceof Boolean b ? b : def;
    }

    public int getInt(String key, int def) {
        Object v = values.get(key);
        return v instanceof Number n ? n.intValue() : def;
    }

    public double getDouble(String key, double def) {
        Object v = values.get(key);
        return v instanceof Number n ? n.doubleValue() : def;
    }

    public String getString(String key, String def) {
        Object v = values.get(key);
        return v instanceof String s ? s : def;
    }

    public synchronized void set(String key, Object value) {
        values.put(key, value);
        save();
    }

    /** Updates the in-memory value only; call save() once the edit settles. */
    public synchronized void setQuiet(String key, Object value) {
        values.put(key, value);
    }
}
