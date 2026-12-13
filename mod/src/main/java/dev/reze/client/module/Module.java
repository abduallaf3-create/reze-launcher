package dev.reze.client.module;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.client.Minecraft;

/** A feature the player can turn on and off from the Reze menu. */
public abstract class Module {
	public final String id;
	public final String name;
	public final String description;
	public final Category category;
	/** One short glyph drawn on the module's card. */
	public final String glyph;
	private boolean enabled;
	private final List<Setting<?>> settings = new ArrayList<>();
	/** Smooth 0..1 value for the card switch animation. */
	public float anim;

	protected Module(String id, String name, String description, Category category, String glyph, boolean enabledByDefault) {
		this.id = id;
		this.name = name;
		this.description = description;
		this.category = category;
		this.glyph = glyph;
		this.enabled = enabledByDefault;
		this.anim = enabledByDefault ? 1f : 0f;
	}

	protected static Minecraft mc() {
		return Minecraft.getInstance();
	}

	protected <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	public List<Setting<?>> settings() {
		return settings;
	}

	public boolean isEnabled() {
		return enabled;
	}

	/** Whether this module has an on/off state (actions-only modules do not). */
	public boolean toggleable() {
		return true;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) return;
		this.enabled = enabled;
		if (enabled) onEnable();
		else onDisable();
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	protected void onEnable() {}

	protected void onDisable() {}

	/** Called every client tick while enabled. */
	public void tick() {}

	public JsonObject save() {
		JsonObject json = new JsonObject();
		json.addProperty("enabled", enabled);
		JsonObject values = new JsonObject();
		for (Setting<?> s : settings) {
			JsonElement v = s.save();
			if (v != null) values.add(s.id, v);
		}
		json.add("settings", values);
		return json;
	}

	public void load(JsonObject json) {
		if (json.has("enabled")) {
			enabled = json.get("enabled").getAsBoolean();
			anim = enabled ? 1f : 0f;
		}
		if (json.has("settings") && json.get("settings").isJsonObject()) {
			JsonObject values = json.getAsJsonObject("settings");
			for (Setting<?> s : settings) s.load(values.get(s.id));
		}
	}

	/** Re-applies the saved state once the game is ready (for modules that change game options). */
	public void applyLoaded() {
		if (enabled) onEnable();
	}
}
