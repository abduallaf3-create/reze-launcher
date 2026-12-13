package dev.reze.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.fabricmc.loader.api.FabricLoader;

import dev.reze.client.hud.HudModule;
import dev.reze.client.hud.HudModules;
import dev.reze.client.module.Module;
import dev.reze.client.module.Modules;

/** Holds every module and RezeConfig's preferences, saved to config/reze-client.json. */
public final class ModuleManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final List<Module> modules = new ArrayList<>();
	private final List<HudModule> hud = new ArrayList<>();
	private final Prefs prefs = new Prefs();
	private final Path file = FabricLoader.getInstance().getConfigDir().resolve("reze-client.json");
	private long dirtySince;

	public ModuleManager() {
		hud.addAll(HudModules.all());
		modules.addAll(hud);
		modules.addAll(Modules.all());
	}

	public List<Module> modules() {
		return modules;
	}

	public Prefs prefs() {
		return prefs;
	}

	public List<HudModule> hud() {
		return hud;
	}

	@SuppressWarnings("unchecked")
	public <T extends Module> T get(Class<T> type) {
		for (Module m : modules) {
			if (type.isInstance(m)) return (T) m;
		}
		throw new IllegalArgumentException(type.getName());
	}

	public void load() {
		if (!Files.exists(file)) return;
		try {
			JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!root.isJsonObject()) return;
			JsonObject all = root.getAsJsonObject();
			if (all.has("rezeconfig") && all.get("rezeconfig").isJsonObject()) prefs.load(all.getAsJsonObject("rezeconfig"));
			for (Module m : modules) {
				JsonElement json = all.get(m.id);
				if (json != null && json.isJsonObject()) m.load(json.getAsJsonObject());
			}
		} catch (IOException | RuntimeException e) {
			RezeClient.LOG.warn("Could not read {}: {}", file, e.toString());
		}
	}

	/** Marks the config as changed; it is written a moment later so slider drags do not spam the disk. */
	public void markDirty() {
		dirtySince = System.currentTimeMillis();
	}

	public void tick() {
		if (dirtySince != 0 && System.currentTimeMillis() - dirtySince > 750) {
			dirtySince = 0;
			save();
		}
	}

	public void save() {
		JsonObject all = new JsonObject();
		all.add("rezeconfig", prefs.save());
		for (Module m : modules) all.add(m.id, m.save());
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(all), StandardCharsets.UTF_8);
		} catch (IOException e) {
			RezeClient.LOG.warn("Could not save {}: {}", file, e.toString());
		}
	}
}
