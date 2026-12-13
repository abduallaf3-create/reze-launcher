package dev.reze.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A user-editable option on a module. */
public abstract class Setting<T> {
	public final String id;
	public final String label;
	protected T value;
	protected final T defaultValue;

	protected Setting(String id, String label, T defaultValue) {
		this.id = id;
		this.label = label;
		this.value = defaultValue;
		this.defaultValue = defaultValue;
	}

	public T get() {
		return value;
	}

	public void set(T value) {
		this.value = value;
	}

	public abstract JsonElement save();

	public abstract void load(JsonElement json);

	public static final class Bool extends Setting<Boolean> {
		public Bool(String id, String label, boolean def) {
			super(id, label, def);
		}

		public void toggle() {
			value = !value;
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement json) {
			if (json != null && json.isJsonPrimitive()) value = json.getAsBoolean();
		}
	}

	/** One of a fixed list of named options. */
	public static final class Choice extends Setting<Integer> {
		public final String[] options;

		public Choice(String id, String label, int def, String... options) {
			super(id, label, def);
			this.options = options;
		}

		public String current() {
			return options[Math.floorMod(value, options.length)];
		}

		public void cycle(int step) {
			value = Math.floorMod(value + step, options.length);
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement json) {
			if (json != null && json.isJsonPrimitive()) value = Math.floorMod(json.getAsInt(), options.length);
		}
	}

	/** A whole number between min and max, edited with a slider. */
	public static final class Number extends Setting<Integer> {
		public final int min;
		public final int max;
		public final String unit;

		public Number(String id, String label, int def, int min, int max, String unit) {
			super(id, label, def);
			this.min = min;
			this.max = max;
			this.unit = unit;
		}

		@Override
		public void set(Integer value) {
			this.value = Math.max(min, Math.min(max, value));
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement json) {
			if (json != null && json.isJsonPrimitive()) set(json.getAsInt());
		}
	}

	/** An ARGB colour picked from the theme swatches. */
	public static final class Color extends Setting<Integer> {
		public Color(String id, String label, int def) {
			super(id, label, def);
		}

		@Override
		public JsonElement save() {
			return new JsonPrimitive(value);
		}

		@Override
		public void load(JsonElement json) {
			if (json != null && json.isJsonPrimitive()) value = json.getAsInt();
		}
	}

	/** A button that runs something instead of storing a value. */
	public static final class Action extends Setting<Runnable> {
		public Action(String id, String label, Runnable run) {
			super(id, label, run);
		}

		@Override
		public JsonElement save() {
			return null;
		}

		@Override
		public void load(JsonElement json) {}
	}
}
