package dev.reze.client.util;

/** RezeConfig colours (ARGB). The active preset is picked on the Themes page. */
public final class Theme {
	private Theme() {}

	/** One colour set for the whole menu. */
	public record Preset(String name, int accent, int accentHover, int panel, int sidebar, int card, int cardHover, int field, int text, int muted, int track) {}

	public static final Preset[] PRESETS = {
		new Preset("Crimson", 0xFFE11D48, 0xFFF43F5E, 0xF2120E11, 0xFF181216, 0xFF1F171C, 0xFF281E24, 0xFF1A1418, 0xFFF4E7EC, 0xFF9A8790, 0xFF3A2E35),
		new Preset("Midnight", 0xFF3B82F6, 0xFF60A5FA, 0xF20D1018, 0xFF12161F, 0xFF181D28, 0xFF202634, 0xFF141924, 0xFFE8EDF7, 0xFF8691A8, 0xFF2C3446),
		new Preset("Violet", 0xFF8B5CF6, 0xFFA78BFA, 0xF2110E18, 0xFF17131F, 0xFF1E1928, 0xFF272033, 0xFF181422, 0xFFEFEAF8, 0xFF958BA8, 0xFF352D44),
		new Preset("Forest", 0xFF22C55E, 0xFF4ADE80, 0xF20C120E, 0xFF111813, 0xFF17201A, 0xFF1F2B23, 0xFF131B16, 0xFFE7F3EA, 0xFF86A08E, 0xFF2B3A30),
		new Preset("Sunset", 0xFFF97316, 0xFFFB923C, 0xF2140F0C, 0xFF1B1511, 0xFF231B16, 0xFF2D231C, 0xFF1D1612, 0xFFF7EDE6, 0xFFA8958A, 0xFF3D3029),
		new Preset("Lagoon", 0xFF06B6D4, 0xFF22D3EE, 0xF20B1315, 0xFF10191C, 0xFF162226, 0xFF1D2C31, 0xFF121C1F, 0xFFE5F4F6, 0xFF83A1A6, 0xFF29393D),
		new Preset("Mono", 0xFFE5E5E5, 0xFFFFFFFF, 0xF20F0F10, 0xFF151516, 0xFF1C1C1E, 0xFF262628, 0xFF171718, 0xFFF2F2F2, 0xFF8E8E93, 0xFF333336),
	};

	public static int ACCENT;
	public static int ACCENT_HOVER;
	public static int ACCENT_SOFT;
	public static int ACCENT_EDGE;
	/** Text drawn on top of the accent colour. */
	public static int ON_ACCENT;
	public static int PANEL;
	public static int SIDEBAR;
	public static int CARD;
	public static int CARD_HOVER;
	public static int CARD_ON;
	public static int FIELD;
	public static int BORDER = 0x1FFFFFFF;
	public static int TEXT;
	public static int MUTED;
	public static int SUBTLE;
	public static int TRACK_OFF;
	public static final int SCRIM = 0x88000000;
	private static int current = -1;

	static {
		apply(0);
	}

	public static int current() {
		return current;
	}

	public static void apply(int index) {
		if (index < 0 || index >= PRESETS.length) index = 0;
		current = index;
		Preset p = PRESETS[index];
		ACCENT = p.accent();
		ACCENT_HOVER = p.accentHover();
		ACCENT_SOFT = (p.accent() & 0x00FFFFFF) | 0x33000000;
		ACCENT_EDGE = (p.accent() & 0x00FFFFFF) | 0x66000000;
		ON_ACCENT = luminance(p.accent()) > 0.6 ? 0xFF111111 : 0xFFFFFFFF;
		PANEL = p.panel();
		SIDEBAR = p.sidebar();
		CARD = p.card();
		CARD_HOVER = p.cardHover();
		CARD_ON = mix(p.card(), p.accent(), 0.12f);
		FIELD = p.field();
		TEXT = p.text();
		MUTED = p.muted();
		SUBTLE = mix(p.text(), p.muted(), 0.45f);
		TRACK_OFF = p.track();
	}

	public static int mix(int a, int b, float t) {
		int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
		int g = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
		int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
		return 0xFF000000 | (r << 16) | (g << 8) | bl;
	}

	private static double luminance(int c) {
		return (0.299 * ((c >> 16) & 0xFF) + 0.587 * ((c >> 8) & 0xFF) + 0.114 * (c & 0xFF)) / 255.0;
	}

	/** Colours users can pick for HUD text and highlights. */
	public static final int[] SWATCHES = {
		0xFFFFFFFF, 0xFFE11D48, 0xFFF97316, 0xFFFACC15, 0xFF22C55E,
		0xFF06B6D4, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899, 0xFF9CA3AF,
	};
}
