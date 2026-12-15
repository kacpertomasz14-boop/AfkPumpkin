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

/** Konfiguracja zapisywana w config/afkpumpkin.json. */
public final class AfkConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static AfkConfig instance;

	public Map<String, Boolean> features = new LinkedHashMap<>();
	public Map<String, AreaData> areas = new LinkedHashMap<>();
	public Stats total = new Stats();
	public int areaRadius = 10;

	// Dane tylko na czas sesji (nie są zapisywane).
	private transient Map<String, AreaData> transientAreas = new HashMap<>();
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
		return FabricLoader.getInstance().getConfigDir().resolve("afkpumpkin.json");
	}

	private static AfkConfig load() {
		AfkConfig cfg = null;
		Path p = path();
		if (Files.exists(p)) {
			try (Reader r = Files.newBufferedReader(p)) {
				cfg = GSON.fromJson(r, AfkConfig.class);
			} catch (Exception e) {
				AfkPumpkinMod.LOGGER.warn("Nie udało się wczytać konfiguracji, używam domyślnej", e);
			}
		}
		if (cfg == null) {
			cfg = new AfkConfig();
		}
		cfg.fixup();
		return cfg;
	}

	private void fixup() {
		if (features == null) features = new LinkedHashMap<>();
		if (areas == null) areas = new LinkedHashMap<>();
		if (total == null) total = new Stats();
		if (transientAreas == null) transientAreas = new HashMap<>();
		if (session == null) session = new Stats();
		if (areaRadius < 1 || areaRadius > 64) areaRadius = 10;
		for (Feature f : Feature.values()) {
			features.putIfAbsent(f.name(), f.defaultValue);
		}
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
			AfkPumpkinMod.LOGGER.warn("Nie udało się zapisać konfiguracji", e);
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
		return isEnabled(Feature.REMEMBER_AREA) ? areas.get(key) : transientAreas.get(key);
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
