package dev.reze.client.util;

/** Reze's in-game colours (ARGB), matching the launcher's Crimson theme. */
public final class Theme {
	private Theme() {}

	public static final int ACCENT = 0xFFE11D48;
	public static final int ACCENT_SOFT = 0x33E11D48;
	public static final int PANEL = 0xF2120E11;
	public static final int SIDEBAR = 0xFF181216;
	public static final int CARD = 0xFF1F171C;
	public static final int CARD_HOVER = 0xFF281E24;
	public static final int CARD_ON = 0xFF2A1A21;
	public static final int BORDER = 0x1FFFFFFF;
	public static final int TEXT = 0xFFF4E7EC;
	public static final int MUTED = 0xFF9A8790;
	public static final int TRACK_OFF = 0xFF3A2E35;
	public static final int SCRIM = 0x88000000;

	/** Colours users can pick for HUD text and highlights. */
	public static final int[] SWATCHES = {
		0xFFFFFFFF, 0xFFE11D48, 0xFFF97316, 0xFFFACC15, 0xFF22C55E,
		0xFF06B6D4, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899, 0xFF9CA3AF,
	};
}
