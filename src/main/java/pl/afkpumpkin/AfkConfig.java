
package pl.afkpumpkin;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import net.fabricmc.loader.api.FabricLoader;

/** Konfiguracja moda AfkPumpkin. */
public final class AfkConfig {

    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static AfkConfig instance;

    public Map<String, Boolean> features = new LinkedHashMap<>();
    public Map<String, AreaData> areas = new LinkedHashMap<>();
    public Stats total = new Stats();

    public int areaRadius = 10;

    // Kamera
    public boolean smoothCamera = true;
    public double cameraSmoothness = 0.15;
    public double cameraRotationSpeed = 2.0;
    public boolean trackPumpkins = true;
    public boolean cameraReturn = true;

    // Latanie
    public boolean autoFlight = false;
    public double flightHeight = 5.0;
    public double flightSpeed = 1.0;
    public double farmDistance = 3.0;

    // Zbieranie
    public int collectionRadius = 10;
    public int detectionRadius = 64;
    public int scanFrequency = 10;
    public int collectionLimit = 64;

    // Farma i naprawa
    public boolean detectNewPumpkins = true;
    public boolean autoRepair = false;

    private transient Map<String, AreaData> transientAreas =
            new HashMap<>();

    public transient Stats session = new Stats();
    public transient long activeTicks;
    public transient boolean dirty;

    public static AfkConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance()
                .getConfigDir().resolve("afkpumpkin.json");
    }

    private static AfkConfig load() {
        AfkConfig cfg = null;
        Path p = path();

        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                cfg = GSON.fromJson(r, AfkConfig.class);
            } catch (Exception e) {
                AfkPumpkinMod.LOGGER.warn(
                        "Nie udało się wczytać konfiguracji", e);
            }
        }

        if (cfg == null) {
            cfg = new AfkConfig();
        }

        cfg.fixup();
        return cfg;
    }

    private void fixup() {
        if (features == null) {
            features = new LinkedHashMap<>();
        }

        if (areas == null) {
            areas = new LinkedHashMap<>();
        }

        if (total == null) {
            total = new Stats();
        }

        if (transientAreas == null) {
            transientAreas = new HashMap<>();
        }

        if (session == null) {
            session = new Stats();
        }

        areaRadius = clamp(areaRadius, 1, 128);

        cameraSmoothness = clamp(cameraSmoothness, 0.01, 1.0);
        cameraRotationSpeed = clamp(cameraRotationSpeed, 0.1, 20.0);

        flightHeight = clamp(flightHeight, 1.0, 100.0);
        flightSpeed = clamp(flightSpeed, 0.1, 5.0);
        farmDistance = clamp(farmDistance, 1.0, 32.0);

        collectionRadius = clamp(collectionRadius, 1, 64);

        // ZWIĘKSZONY PROMIEŃ WYKRYWANIA FARMY
        detectionRadius = clamp(detectionRadius, 1, 128);

        scanFrequency = clamp(scanFrequency, 1, 200);
        collectionLimit = clamp(collectionLimit, 1, 2304);

        for (Feature f : Feature.values()) {
            features.putIfAbsent(f.name(), f.defaultValue);
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        if (!Double.isFinite(value)) {
            return min;
        }

        return Math.max(min, Math.min(max, value));
    }

    public synchronized void save() {
        try {
            Path p = path();
            Files.createDirectories(p.getParent());

            try (Writer w = Files.newBufferedWriter(p)) {
                GSON.toJson(this, w);
            }

            dirty = false;

        } catch (IOException e) {
            AfkPumpkinMod.LOGGER.warn(
                    "Nie udało się zapisać konfiguracji", e);
        }
    }

    public boolean isEnabled(Feature f) {
        return features.getOrDefault(f.name(), f.defaultValue);
    }

    public void set(Feature f, boolean value) {
        features.put(f.name(), value);
        dirty = true;
    }

    public void toggle(Feature f) {
        set(f, !isEnabled(f));
    }

    public AreaData getArea(String key) {
        return isEnabled(Feature.REMEMBER_AREA)
                ? areas.get(key)
                : transientAreas.get(key);
    }

    public void setArea(String key, AreaData area) {
        if (isEnabled(Feature.REMEMBER_AREA)) {
            areas.put(key, area);
        } else {
            transientAreas.put(key, area);
        }

        dirty = true;
    }

    public void clearArea(String key) {
        areas.remove(key);
        transientAreas.remove(key);
        dirty = true;
    }
}
