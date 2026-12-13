package dev.reze.client;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.reze.client.module.Setting;
import dev.reze.client.util.Theme;

/** RezeConfig's own preferences, shown on the Preferences page. */
public final class Prefs {
	private final List<Setting<?>> menu = new ArrayList<>();
	private final List<Setting<?>> hud = new ArrayList<>();

	public final Setting.Bool keyCloses = add(menu, new Setting.Bool("key_closes", "Menu key closes RezeConfig", true));
	public final Setting.Bool startInHud = add(menu, new Setting.Bool("start_in_hud", "Open the HUD editor first", false));
	public final Setting.Bool pauseGame = add(menu, new Setting.Bool("pause_game", "Pause singleplayer while open", false));
	public final Setting.Choice rememberPage = add(menu, new Setting.Choice("remember_page", "Remember last page", 1, "Never", "15 seconds", "1 minute", "Always"));
	public final Setting.Bool dimWorld = add(menu, new Setting.Bool("dim_world", "Dim the game behind the menu", true));
	public final Setting.Bool animations = add(menu, new Setting.Bool("animations", "Smooth animations", true));

	public final Setting.Bool snap = add(hud, new Setting.Bool("hud_snap", "Snap to edges and centre", true));
	public final Setting.Bool hints = add(hud, new Setting.Bool("hud_hints", "Show editor hints", true));
	public final Setting.Bool guides = add(hud, new Setting.Bool("hud_guides", "Show centre guides", true));

	private int theme;

	private static <S extends Setting<?>> S add(List<Setting<?>> list, S s) {
		list.add(s);
		return s;
	}

	public List<Setting<?>> menuSettings() {
		return menu;
	}

	public List<Setting<?>> hudSettings() {
		return hud;
	}

	public int theme() {
		return theme;
	}

	public void setTheme(int index) {
		theme = index;
		Theme.apply(index);
	}

	/** How long the last page is remembered, in milliseconds (-1 forever, 0 never). */
	public long rememberMillis() {
		return switch (rememberPage.get()) {
			case 0 -> 0;
			case 1 -> 15_000;
			case 2 -> 60_000;
			default -> -1;
		};
	}

	public JsonObject save() {
		JsonObject json = new JsonObject();
		json.addProperty("theme", theme);
		for (List<Setting<?>> list : List.of(menu, hud)) {
			for (Setting<?> s : list) {
				JsonElement v = s.save();
				if (v != null) json.add(s.id, v);
			}
		}
		return json;
	}

	public void load(JsonObject json) {
		if (json.has("theme")) setTheme(json.get("theme").getAsInt());
		for (List<Setting<?>> list : List.of(menu, hud)) {
			for (Setting<?> s : list) s.load(json.get(s.id));
		}
	}
}
