package dev.soupclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final class Settings {
        public boolean enabled;
        /** Posición como fracción del hueco libre: no cambia con la resolución ni la escala. */
        public float x, y;
        public float scale = 1f;
        public int color = 0xFFFFFFFF;
        public boolean background = true;
    }

    public Map<String, Settings> modules = new LinkedHashMap<>();
    public float zoom = 4f;

    public static Config load(Path file) {
        if (!Files.exists(file)) return new Config();
        try {
            Config config = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Config.class);
            if (config == null) return new Config();
            if (config.modules == null) config.modules = new LinkedHashMap<>();
            config.modules.values().removeIf(s -> s == null);
            for (Settings s : config.modules.values()) {
                s.x = clamp(s.x, 0, 1, 0);
                s.y = clamp(s.y, 0, 1, 0);
                s.scale = clamp(s.scale, 0.5f, 2f, 1);
            }
            config.zoom = clamp(config.zoom, 1.5f, 10f, 4);
            return config;
        } catch (IOException | RuntimeException e) {
            // Archivo dañado: se guarda una copia antes de usar los valores por defecto.
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                SoupClient.LOGGER.warn("No se pudo copiar la configuración dañada", ignored);
            }
            return new Config();
        }
    }

    public void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            SoupClient.LOGGER.warn("No se pudo guardar la configuración", e);
        }
    }

    private static float clamp(float v, float min, float max, float fallback) {
        return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }
}
