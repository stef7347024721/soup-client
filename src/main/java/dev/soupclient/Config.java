package dev.soupclient;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String[] DEFAULT_PROFILES = {"Testing", "Main", "Latest Version PvP", "Lower Version PvP"};

    public static final class Settings {
        public boolean enabled;
        /** Posición como fracción del hueco libre: no cambia con la resolución ni la escala. */
        public float x, y;
        public float scale = 1f;
        public int color = 0xFFFFFFFF;
        public boolean background = true;
    }

    public record Waypoint(String name, int x, int y, int z, String dimension) {}

    public Map<String, Map<String, Settings>> profiles = new LinkedHashMap<>();
    public String profile = "Main";
    public List<Waypoint> waypoints = new ArrayList<>();
    public float zoom = 4f;
    /** Menos sensibilidad del ratón mientras hay zoom. */
    public boolean zoomSlow;
    /** Formato 0.2: se traslada al perfil Main al cargar. */
    private Map<String, Settings> modules;

    public Map<String, Settings> active() {
        return profiles.get(profile);
    }

    /** Crea un perfil como copia del actual y lo selecciona. */
    public String addProfile() {
        int n = profiles.size() + 1;
        while (profiles.containsKey("Profile " + n)) n++;
        String name = "Profile " + n;
        Map<String, Settings> copy = new LinkedHashMap<>();
        active().forEach((id, s) -> copy.put(id, GSON.fromJson(GSON.toJson(s), Settings.class)));
        profiles.put(name, copy);
        profile = name;
        return name;
    }

    /** Devuelve false si el nombre está vacío o ya existe. Conserva el orden. */
    public boolean rename(String from, String to) {
        String name = to.strip();
        if (name.isEmpty() || !profiles.containsKey(from) || (!name.equals(from) && profiles.containsKey(name))) return false;
        Map<String, Map<String, Settings>> next = new LinkedHashMap<>();
        profiles.forEach((k, v) -> next.put(k.equals(from) ? name : k, v));
        profiles = next;
        if (profile.equals(from)) profile = name;
        return true;
    }

    public void remove(String name) {
        if (profiles.size() < 2) return;
        profiles.remove(name);
        if (profile.equals(name)) profile = profiles.keySet().iterator().next();
    }

    public static Config load(Path file) {
        if (!Files.exists(file)) return new Config().sanitize();
        try {
            Config config = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Config.class);
            return (config == null ? new Config() : config).sanitize();
        } catch (IOException | RuntimeException e) {
            // Archivo dañado: se guarda una copia antes de usar los valores por defecto.
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                SoupClient.LOGGER.warn("No se pudo copiar la configuración dañada", ignored);
            }
            return new Config().sanitize();
        }
    }

    private Config sanitize() {
        if (profiles == null) profiles = new LinkedHashMap<>();
        profiles.values().removeIf(p -> p == null);
        if (profiles.isEmpty()) {
            for (String name : DEFAULT_PROFILES) profiles.put(name, new LinkedHashMap<>());
            if (modules != null) profiles.get("Main").putAll(modules);
        }
        modules = null;
        for (Map<String, Settings> p : profiles.values()) {
            p.values().removeIf(s -> s == null);
            for (Settings s : p.values()) {
                s.x = clamp(s.x, 0, 1, 0);
                s.y = clamp(s.y, 0, 1, 0);
                s.scale = clamp(s.scale, 0.5f, 2f, 1);
            }
        }
        if (profile == null || !profiles.containsKey(profile)) profile = profiles.keySet().iterator().next();
        if (waypoints == null) waypoints = new ArrayList<>();
        waypoints.removeIf(w -> w == null || w.name() == null || w.dimension() == null);
        zoom = clamp(zoom, 1.5f, 10f, 4);
        return this;
    }

    public void save(Path file) {
        write(file, toJson());
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    static void write(Path file, String json) {
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            SoupClient.LOGGER.warn("No se pudo guardar la configuración", e);
        }
    }

    private static float clamp(float v, float min, float max, float fallback) {
        return Float.isFinite(v) ? Math.max(min, Math.min(max, v)) : fallback;
    }
}
