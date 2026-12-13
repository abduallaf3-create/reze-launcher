package dev.reze.client.module;

public enum Category {
	HUD("HUD", "#"),
	PVP("PvP", "x"),
	VISUALS("Visuals", "*"),
	CAMERA("Camera", "o"),
	PERFORMANCE("Performance", ">");

	public final String label;
	public final String glyph;

	Category(String label, String glyph) {
		this.label = label;
		this.glyph = glyph;
	}
}
