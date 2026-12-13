package dev.reze.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Small drawing helpers on top of the vanilla GUI extractor. */
public final class Draw {
	private Draw() {}

	public static Font font() {
		return Minecraft.getInstance().font;
	}

	/** Filled rectangle with rounded corners, drawn as horizontal strips. */
	public static void rounded(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int color) {
		int w = x2 - x1;
		int h = y2 - y1;
		if (w <= 0 || h <= 0) return;
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (r == 0) {
			g.fill(x1, y1, x2, y2, color);
			return;
		}
		g.fill(x1, y1 + r, x2, y2 - r, color);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
			g.fill(x1 + inset, y1 + i, x2 - inset, y1 + i + 1, color);
			g.fill(x1 + inset, y2 - i - 1, x2 - inset, y2 - i, color);
		}
	}

	/** Rounded rectangle with a 1px border. */
	public static void roundedBordered(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int r, int fill, int border) {
		rounded(g, x1, y1, x2, y2, r, border);
		rounded(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, Math.max(0, r - 1), fill);
	}

	/** An on/off pill switch whose top-left corner is at (x, y). */
	public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on, float anim) {
		int w = 22;
		int h = 12;
		int track = on ? Theme.ACCENT : Theme.TRACK_OFF;
		rounded(g, x, y, x + w, y + h, 6, track);
		int knobX = (int) (x + 2 + (w - 12) * anim);
		rounded(g, knobX, y + 2, knobX + 8, y + 10, 4, 0xFFFFFFFF);
	}

	public static boolean inside(double mx, double my, int x1, int y1, int x2, int y2) {
		return mx >= x1 && mx < x2 && my >= y1 && my < y2;
	}

	/** Cuts text to fit `width`, adding an ellipsis when it was shortened. */
	public static String ellipsize(String text, int width) {
		Font font = font();
		if (font.width(text) <= width) return text;
		String dots = "...";
		return font.plainSubstrByWidth(text, Math.max(0, width - font.width(dots))) + dots;
	}

	public static int withAlpha(int rgb, int alpha) {
		return (alpha & 0xFF) << 24 | (rgb & 0xFFFFFF);
	}
}
