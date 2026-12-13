package dev.reze.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import net.fabricmc.loader.api.FabricLoader;

import dev.reze.client.Prefs;
import dev.reze.client.RezeClient;
import dev.reze.client.hud.HudModule;
import dev.reze.client.module.Category;
import dev.reze.client.module.Module;
import dev.reze.client.module.Setting;
import dev.reze.client.util.Draw;
import dev.reze.client.util.Theme;

/**
 * RezeConfig: one place for every Reze Client option. Pages for mods, keybinds,
 * themes and preferences, plus the HUD editor.
 */
public final class RezeConfigScreen extends Screen {
	private static final int SIDEBAR = 136;
	private static final int CARD_H = 42;
	private static final int GAP = 8;

	private enum Page {
		MODS("Mods", "#"),
		KEYBINDS("Keybinds", "K"),
		THEMES("Themes", "*"),
		PREFERENCES("Preferences", "@");

		final String label;
		final String glyph;

		Page(String label, String glyph) {
			this.label = label;
			this.glyph = glyph;
		}
	}

	private record KeyEntry(KeyMapping key, String label, String description) {}

	private static final Map<String, String> PREF_HELP = Map.of(
			"key_closes", "Pressing the menu key again closes RezeConfig.",
			"start_in_hud", "The menu key opens the HUD editor; Esc there opens the menu.",
			"pause_game", "Stops the world in singleplayer while the menu is open.",
			"remember_page", "Reopens the page you were on if you come back within this time.",
			"dim_world", "Darkens and blurs the game behind the menu.",
			"animations", "Eases the menu in and animates switches.",
			"hud_snap", "Elements snap to the screen edges and centre lines.",
			"hud_hints", "Shows the controls at the bottom of the HUD editor.",
			"hud_guides", "Draws faint lines through the middle of the screen.");

	// remembered between openings
	private static Page lastPage = Page.MODS;
	private static Category lastCategory;
	private static long closedAt;

	private record Region(int x1, int y1, int x2, int y2, Runnable action) {}

	private record Slider(Setting.Number setting, int x1, int x2) {}

	private final List<Region> regions = new ArrayList<>();
	private Page page;
	private Category category;
	private String query = "";
	private boolean searchFocused;
	private double scroll;
	private double scrollTarget;
	private int contentHeight;
	private Module open;
	private Slider dragging;
	private KeyMapping listening;
	private float openAnim;

	// layout, recomputed every frame
	private int px, py, pw, ph, cx1, cy1, cx2, cy2;

	public RezeConfigScreen() {
		super(Component.literal("RezeConfig"));
		long keep = prefs().rememberMillis();
		boolean remember = keep < 0 || (keep > 0 && System.currentTimeMillis() - closedAt <= keep);
		page = remember ? lastPage : Page.MODS;
		category = remember ? lastCategory : null;
		openAnim = prefs().animations.get() ? 0f : 1f;
	}

	/** What the menu key does: the menu, or the HUD editor first if the player prefers that. */
	public static void open() {
		Minecraft mc = Minecraft.getInstance();
		if (prefs().startInHud.get()) mc.setScreenAndShow(new HudEditorScreen(true));
		else mc.setScreenAndShow(new RezeConfigScreen());
	}

	/** Opens straight on a page (MODS, KEYBINDS, THEMES or PREFERENCES); used by the screenshot test. */
	public static RezeConfigScreen ofPage(String name) {
		RezeConfigScreen screen = new RezeConfigScreen();
		screen.goTo(Page.valueOf(name));
		return screen;
	}

	private static Prefs prefs() {
		return RezeClient.modules().prefs();
	}

	private static void changed() {
		RezeClient.modules().markDirty();
	}

	@Override
	public boolean isPauseScreen() {
		return prefs().pauseGame.get();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		if (prefs().dimWorld.get()) super.extractBackground(g);
	}

	private void goTo(Page p) {
		page = p;
		open = null;
		listening = null;
		scrollTarget = 0;
		scroll = 0;
		if (p != Page.MODS) {
			query = "";
			searchFocused = false;
		}
	}

	private List<Module> visibleModules() {
		String q = query.toLowerCase(Locale.ROOT).trim();
		List<Module> out = new ArrayList<>();
		for (Module m : RezeClient.modules().modules()) {
			if (!q.isEmpty()) {
				if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)) out.add(m);
			} else if (category == null || m.category == category) {
				out.add(m);
			}
		}
		return out;
	}

	private void layout() {
		pw = Math.min(700, width - 24);
		ph = Math.min(400, height - 24);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		cx1 = px + SIDEBAR + 16;
		cx2 = px + pw - 16;
		cy1 = py + (page == Page.MODS && open == null && query.isBlank() ? 66 : 46);
		cy2 = py + ph - 12;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		regions.clear();
		layout();
		int mx = g.mouseX();
		int my = g.mouseY();
		Font font = Draw.font();
		openAnim += (1f - openAnim) * 0.25f;
		scroll += (scrollTarget - scroll) * (prefs().animations.get() ? 0.35 : 1.0);

		if (prefs().dimWorld.get()) g.fill(0, 0, width, height, Theme.SCRIM);

		g.pose().pushMatrix();
		float s = 0.96f + 0.04f * openAnim;
		g.pose().translate(width / 2f, height / 2f);
		g.pose().scale(s);
		g.pose().translate(-width / 2f, -height / 2f);

		Draw.roundedBordered(g, px, py, px + pw, py + ph, 10, Theme.PANEL, Theme.BORDER);
		drawSidebar(g, mx, my, font);
		drawHeader(g, mx, my, font);

		g.enableScissor(cx1 - 2, cy1, cx2 + 10, cy2);
		int y0 = cy1 - (int) scroll;
		int end = switch (page) {
			case MODS -> open != null ? drawModuleSettings(g, mx, my, font, y0) : drawMods(g, mx, my, font, y0);
			case KEYBINDS -> drawKeybinds(g, mx, my, font, y0);
			case THEMES -> drawThemes(g, mx, my, font, y0);
			case PREFERENCES -> drawPreferences(g, mx, my, font, y0);
		};
		g.disableScissor();
		contentHeight = end - y0;

		int view = cy2 - cy1;
		if (contentHeight > view) {
			int barH = Math.max(20, view * view / contentHeight);
			int barY = cy1 + (int) ((view - barH) * (scroll / Math.max(1, contentHeight - view)));
			Draw.rounded(g, cx2 + 5, barY, cx2 + 8, barY + barH, 1, 0x55FFFFFF);
		}
		g.pose().popMatrix();
	}

	// ---------------------------------------------------------------- sidebar

	private void drawSidebar(GuiGraphicsExtractor g, int mx, int my, Font font) {
		int sx2 = px + SIDEBAR;
		Draw.rounded(g, px + 1, py + 1, sx2, py + ph - 1, 9, Theme.SIDEBAR);
		g.fill(sx2 - 9, py + 1, sx2, py + ph - 1, Theme.SIDEBAR);
		g.verticalLine(sx2, py + 1, py + ph - 2, Theme.BORDER);

		// wordmark: REZE in text colour, CONFIG in the accent
		float scale = 1.5f;
		int wordW = (int) ((font.width("REZE") + font.width("CONFIG")) * scale);
		g.pose().pushMatrix();
		g.pose().translate(px + (SIDEBAR - wordW) / 2f, py + 14);
		g.pose().scale(scale);
		g.text(font, "REZE", 0, 0, Theme.TEXT, false);
		g.text(font, "CONFIG", font.width("REZE"), 0, Theme.ACCENT, false);
		g.pose().popMatrix();

		int x1 = px + 8;
		int x2 = sx2 - 8;
		int fy = py + ph - 36;
		int hy = fy - 28;
		// drop the search row and section titles when the window is short
		boolean compact = hy - (py + 36) < 30 + 11 + 44 + 6 + 11 + 44;
		int y = py + 36;
		if (!compact) {
		// search shortcut
		boolean sh = Draw.inside(mx, my, x1, y, x2, y + 20);
		Draw.roundedBordered(g, x1, y, x2, y + 20, 6, sh ? Theme.CARD_HOVER : Theme.FIELD, searchFocused ? Theme.ACCENT_EDGE : Theme.BORDER);
		g.text(font, "?", x1 + 8, y + 6, Theme.MUTED, false);
		g.text(font, "Search", x1 + 20, y + 6, Theme.SUBTLE, false);
		g.text(font, "type", x2 - 6 - font.width("type"), y + 6, Theme.MUTED, false);
		regions.add(new Region(x1, y, x2, y + 20, () -> {
			goTo(Page.MODS);
			searchFocused = true;
		}));
		y += 30;
		y = section(g, font, y, "MODS & OPTIONS");
		}
		y = navItem(g, mx, my, font, y, Page.MODS);
		y = navItem(g, mx, my, font, y, Page.KEYBINDS);
		if (!compact) {
			y += 6;
			y = section(g, font, y, "PERSONALIZATION");
		}
		y = navItem(g, mx, my, font, y, Page.THEMES);
		y = navItem(g, mx, my, font, y, Page.PREFERENCES);

		// footer: Edit HUD and the player
		g.horizontalLine(px + 1, sx2 - 1, fy, Theme.BORDER);
		boolean hh = Draw.inside(mx, my, x1, hy, x2, hy + 22);
		Draw.rounded(g, x1, hy, x2, hy + 22, 6, hh ? Theme.ACCENT_HOVER : Theme.ACCENT);
		g.centeredText(font, "Edit HUD", (x1 + x2) / 2, hy + 7, Theme.ON_ACCENT);
		regions.add(new Region(x1, hy, x2, hy + 22, () -> Minecraft.getInstance().setScreenAndShow(new HudEditorScreen(true))));

		String name = Minecraft.getInstance().getUser().getName();
		int ay = fy + 8;
		Draw.rounded(g, x1 + 2, ay, x1 + 22, ay + 20, 5, Theme.ACCENT_SOFT);
		g.centeredText(font, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT), x1 + 12, ay + 6, Theme.ACCENT);
		g.text(font, Draw.ellipsize(name, x2 - x1 - 34), x1 + 28, ay + 1, Theme.TEXT, false);
		g.text(font, "Fabric " + minecraftVersion(), x1 + 28, ay + 11, Theme.MUTED, false);
	}

	private static String minecraftVersion() {
		return FabricLoader.getInstance().getModContainer("minecraft")
				.map(c -> c.getMetadata().getVersion().getFriendlyString())
				.orElse("");
	}

	private int section(GuiGraphicsExtractor g, Font font, int y, String label) {
		g.pose().pushMatrix();
		g.pose().translate(px + 14, y);
		g.pose().scale(0.75f);
		g.text(font, label, 0, 0, Theme.MUTED, false);
		g.pose().popMatrix();
		return y + 11;
	}

	private int navItem(GuiGraphicsExtractor g, int mx, int my, Font font, int y, Page p) {
		int x1 = px + 8;
		int x2 = px + SIDEBAR - 8;
		boolean active = page == p;
		boolean hover = Draw.inside(mx, my, x1, y, x2, y + 20);
		if (active) {
			Draw.rounded(g, x1, y, x2, y + 20, 6, Theme.ACCENT_SOFT);
			Draw.rounded(g, x1, y + 5, x1 + 3, y + 15, 1, Theme.ACCENT);
		} else if (hover) {
			Draw.rounded(g, x1, y, x2, y + 20, 6, 0x14FFFFFF);
		}
		g.text(font, p.glyph, x1 + 9, y + 6, active ? Theme.ACCENT : Theme.MUTED, false);
		g.text(font, p.label, x1 + 22, y + 6, active ? Theme.TEXT : Theme.SUBTLE, false);
		regions.add(new Region(x1, y, x2, y + 20, () -> goTo(p)));
		return y + 22;
	}

	// ---------------------------------------------------------------- header

	private void drawHeader(GuiGraphicsExtractor g, int mx, int my, Font font) {
		int ty = py + 14;
		int tx = cx1;
		String title;
		if (page == Page.MODS && open != null) {
			boolean bh = Draw.inside(mx, my, cx1, ty - 3, cx1 + 18, ty + 15);
			Draw.rounded(g, cx1, ty - 3, cx1 + 18, ty + 15, 9, bh ? 0x33FFFFFF : 0x1AFFFFFF);
			g.centeredText(font, "<", cx1 + 9, ty + 2, Theme.TEXT);
			regions.add(new Region(cx1, ty - 3, cx1 + 18, ty + 15, () -> {
				open = null;
				scrollTarget = 0;
			}));
			tx = cx1 + 26;
			title = open.name;
		} else if (page == Page.MODS && !query.isBlank()) {
			title = "Search";
		} else {
			title = page.label;
		}
		g.pose().pushMatrix();
		g.pose().translate(tx, ty);
		g.pose().scale(1.5f);
		g.text(font, title, 0, 0, Theme.TEXT, false);
		g.pose().popMatrix();

		// close button
		int bx = px + pw - 26;
		boolean ch = Draw.inside(mx, my, bx, ty - 3, bx + 16, ty + 13);
		if (ch) Draw.rounded(g, bx, ty - 3, bx + 16, ty + 13, 8, 0x22FFFFFF);
		g.centeredText(font, "x", bx + 8, ty + 1, ch ? Theme.TEXT : Theme.MUTED);
		regions.add(new Region(bx, ty - 3, bx + 16, ty + 13, this::onClose));

		if (page == Page.MODS && open == null) {
			int sw = Math.min(160, (cx2 - cx1) / 2);
			int sx2 = bx - 10;
			int sx1 = sx2 - sw;
			int sy1 = ty - 5;
			Draw.roundedBordered(g, sx1, sy1, sx2, sy1 + 20, 6, Theme.FIELD, searchFocused ? Theme.ACCENT : Theme.BORDER);
			String shown = query.isEmpty() && !searchFocused ? "Search mods" : query;
			boolean caret = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0;
			g.text(font, Draw.ellipsize(shown, sw - 20) + (caret ? "_" : ""), sx1 + 9, sy1 + 6, query.isEmpty() && !searchFocused ? Theme.MUTED : Theme.TEXT, false);
			regions.add(new Region(sx1, sy1, sx2, sy1 + 20, () -> searchFocused = true));

			if (query.isBlank()) drawCategoryChips(g, mx, my, font, py + 40);
		}
	}

	private void drawCategoryChips(GuiGraphicsExtractor g, int mx, int my, Font font, int y) {
		int x = cx1;
		x = chip(g, mx, my, font, x, y, null, "All");
		for (Category c : Category.values()) x = chip(g, mx, my, font, x, y, c, c.label);
	}

	private int chip(GuiGraphicsExtractor g, int mx, int my, Font font, int x, int y, Category c, String label) {
		int count = 0;
		for (Module m : RezeClient.modules().modules()) if (c == null || m.category == c) count++;
		String text = label + "  " + count;
		int w = font.width(text) + 16;
		if (x + w > cx2) return x;
		boolean active = category == c;
		boolean hover = Draw.inside(mx, my, x, y, x + w, y + 16);
		Draw.roundedBordered(g, x, y, x + w, y + 16, 8, active ? Theme.ACCENT : hover ? Theme.CARD_HOVER : Theme.CARD, active ? Theme.ACCENT : Theme.BORDER);
		g.text(font, label, x + 8, y + 4, active ? Theme.ON_ACCENT : Theme.SUBTLE, false);
		g.text(font, String.valueOf(count), x + 8 + font.width(label + "  "), y + 4, active ? Theme.ON_ACCENT : Theme.MUTED, false);
		regions.add(new Region(x, y, x + w, y + 16, () -> {
			category = c;
			scrollTarget = 0;
		}));
		return x + w + 5;
	}

	// ---------------------------------------------------------------- mods

	private int drawMods(GuiGraphicsExtractor g, int mx, int my, Font font, int y0) {
		List<Module> mods = visibleModules();
		int cols = (cx2 - cx1) >= 300 ? 2 : 1;
		int cw = (cx2 - cx1 - GAP * (cols - 1)) / cols;
		for (int i = 0; i < mods.size(); i++) {
			int x = cx1 + (i % cols) * (cw + GAP);
			int y = y0 + (i / cols) * (CARD_H + GAP);
			if (y + CARD_H < cy1 || y > cy2) continue;
			drawCard(g, mods.get(i), x, y, cw, mx, my, font);
		}
		if (mods.isEmpty()) {
			g.centeredText(font, "Nothing matches \"" + query + "\"", (cx1 + cx2) / 2, y0 + 40, Theme.MUTED);
		}
		int rows = (mods.size() + cols - 1) / cols;
		return y0 + rows * (CARD_H + GAP);
	}

	private void drawCard(GuiGraphicsExtractor g, Module m, int x, int y, int w, int mx, int my, Font font) {
		boolean hover = Draw.inside(mx, my, x, y, x + w, y + CARD_H) && my >= cy1 && my < cy2;
		boolean on = m.isEnabled();
		animate(m, on);
		int fill = on ? Theme.CARD_ON : hover ? Theme.CARD_HOVER : Theme.CARD;
		Draw.roundedBordered(g, x, y, x + w, y + CARD_H, 8, fill, on ? Theme.ACCENT_EDGE : Theme.BORDER);

		int bx = x + 9;
		int by = y + 9;
		Draw.rounded(g, bx, by, bx + 24, by + 24, 6, on ? Theme.ACCENT : Theme.TRACK_OFF);
		g.centeredText(font, m.glyph, bx + 12, by + 8, on ? Theme.ON_ACCENT : Theme.SUBTLE);

		int textX = bx + 32;
		int right = x + w - 10;
		boolean hasSettings = !m.settings().isEmpty();
		int toggleX = right - 22;
		int dotsX = toggleX - 16;
		int textW = (hasSettings ? dotsX : toggleX) - textX - 6;
		g.text(font, Draw.ellipsize(m.name, textW), textX, y + 11, Theme.TEXT, false);
		g.text(font, Draw.ellipsize(m.description, textW), textX, y + 23, Theme.MUTED, false);

		if (m.toggleable()) {
			Draw.toggle(g, toggleX, y + 15, on, m.anim);
			addClipped(x, y, x + w, y + CARD_H, () -> {
				m.toggle();
				changed();
			});
		} else if (hasSettings) {
			addClipped(x, y, x + w, y + CARD_H, () -> openModule(m));
		}
		if (hasSettings) {
			boolean dh = Draw.inside(mx, my, dotsX - 3, y + 12, dotsX + 11, y + 30);
			if (dh) Draw.rounded(g, dotsX - 3, y + 12, dotsX + 11, y + 30, 4, 0x22FFFFFF);
			g.text(font, "...", dotsX, y + 15, dh ? Theme.TEXT : Theme.MUTED, false);
			addClipped(dotsX - 3, y + 12, dotsX + 11, y + 30, () -> openModule(m));
		}
	}

	private void openModule(Module m) {
		open = m;
		scrollTarget = 0;
		scroll = 0;
		searchFocused = false;
	}

	private void animate(Module m, boolean on) {
		float target = on ? 1f : 0f;
		m.anim = prefs().animations.get() ? m.anim + (target - m.anim) * 0.3f : target;
	}

	private int drawModuleSettings(GuiGraphicsExtractor g, int mx, int my, Font font, int y0) {
		Module m = open;
		int y = y0;
		// summary row with the on/off switch
		Draw.roundedBordered(g, cx1, y, cx2, y + 30, 6, m.isEnabled() ? Theme.CARD_ON : Theme.CARD, m.isEnabled() ? Theme.ACCENT_EDGE : Theme.BORDER);
		g.text(font, Draw.ellipsize(m.description, cx2 - cx1 - 60), cx1 + 10, y + 11, Theme.SUBTLE, false);
		if (m.toggleable()) {
			animate(m, m.isEnabled());
			Draw.toggle(g, cx2 - 32, y + 9, m.isEnabled(), m.anim);
			addClipped(cx1, y, cx2, y + 30, () -> {
				m.toggle();
				changed();
			});
		}
		y += 38;
		for (Setting<?> s : m.settings()) y = settingRow(g, s, null, y, mx, my, font);
		if (m instanceof HudModule) {
			g.text(font, "Move this on screen with Edit HUD.", cx1 + 2, y + 4, Theme.MUTED, false);
			y += 16;
		}
		return y;
	}

	// ---------------------------------------------------------------- settings rows

	private int settingRow(GuiGraphicsExtractor g, Setting<?> s, String help, int y, int mx, int my, Font font) {
		int h = (help == null ? 26 : 36) + (s instanceof Setting.Color ? 4 : 0);
		int bottom = y + h - 4;
		if (bottom < cy1 || y > cy2) return y + h;
		boolean hover = Draw.inside(mx, my, cx1, y, cx2, bottom) && my >= cy1 && my < cy2;
		Draw.rounded(g, cx1, y, cx2, bottom, 6, hover ? Theme.CARD_HOVER : Theme.CARD);
		int mid = (y + bottom) / 2;
		if (help == null) {
			g.text(font, s.label, cx1 + 10, mid - 4, Theme.TEXT, false);
		} else {
			g.text(font, s.label, cx1 + 10, mid - 9, Theme.TEXT, false);
			int controlW = s instanceof Setting.Bool ? 40 : s instanceof Setting.Choice ? 110 : 160;
			g.text(font, Draw.ellipsize(help, cx2 - cx1 - controlW - 20), cx1 + 10, mid + 2, Theme.MUTED, false);
		}
		int right = cx2 - 10;
		if (s instanceof Setting.Bool b) {
			Draw.toggle(g, right - 22, mid - 6, b.get(), b.get() ? 1f : 0f);
			addClipped(cx1, y, cx2, bottom, () -> {
				b.toggle();
				changed();
			});
		} else if (s instanceof Setting.Choice c) {
			String v = c.current();
			int bw = Math.max(90, font.width(v) + 34);
			int bx = right - bw;
			boolean bh = Draw.inside(mx, my, bx, mid - 9, right, mid + 9);
			Draw.roundedBordered(g, bx, mid - 9, right, mid + 9, 5, bh ? Theme.CARD_HOVER : Theme.FIELD, Theme.BORDER);
			g.text(font, "<", bx + 6, mid - 4, Theme.MUTED, false);
			g.centeredText(font, v, (bx + right) / 2, mid - 4, Theme.TEXT);
			g.text(font, ">", right - 11, mid - 4, Theme.MUTED, false);
			addClipped(bx, mid - 9, bx + bw / 3, mid + 9, () -> {
				c.cycle(-1);
				changed();
			});
			addClipped(bx + bw / 3, mid - 9, right, mid + 9, () -> {
				c.cycle(1);
				changed();
			});
		} else if (s instanceof Setting.Number n) {
			String v = n.get() + " " + n.unit;
			int vw = font.width(v);
			int barX2 = right - vw - 10;
			int barX1 = barX2 - 110;
			float t = (float) (n.get() - n.min) / Math.max(1, n.max - n.min);
			int knob = barX1 + (int) ((barX2 - barX1) * t);
			Draw.rounded(g, barX1, mid - 1, barX2, mid + 2, 1, Theme.TRACK_OFF);
			Draw.rounded(g, barX1, mid - 1, knob, mid + 2, 1, Theme.ACCENT);
			Draw.rounded(g, knob - 4, mid - 4, knob + 4, mid + 5, 4, 0xFFFFFFFF);
			g.text(font, v, right - vw, mid - 4, Theme.MUTED, false);
			Slider sl = new Slider(n, barX1, barX2);
			addClipped(barX1 - 4, y, barX2 + 4, bottom, () -> dragging = sl);
		} else if (s instanceof Setting.Color col) {
			int size = 12;
			int x = right - Theme.SWATCHES.length * (size + 4);
			for (int c : Theme.SWATCHES) {
				int sx = x;
				Draw.rounded(g, sx, mid - 6, sx + size, mid + 6, 3, c);
				if (col.get() == c) Draw.rounded(g, sx + 4, mid - 2, sx + 8, mid + 2, 2, c == 0xFFFFFFFF ? 0xFF111111 : 0xFFFFFFFF);
				addClipped(sx, mid - 8, sx + size, mid + 8, () -> {
					col.set(c);
					changed();
				});
				x += size + 4;
			}
		} else if (s instanceof Setting.Action a) {
			String label = "Run";
			int bw = font.width(label) + 16;
			boolean bh = Draw.inside(mx, my, right - bw, mid - 8, right, mid + 8);
			Draw.rounded(g, right - bw, mid - 8, right, mid + 8, 5, bh ? Theme.ACCENT_HOVER : Theme.ACCENT);
			g.centeredText(font, label, right - bw / 2, mid - 4, Theme.ON_ACCENT);
			addClipped(right - bw, mid - 8, right, mid + 8, () -> a.get().run());
		}
		return y + h;
	}

	private int heading(GuiGraphicsExtractor g, Font font, int y, String text) {
		if (y + 14 > cy1 && y < cy2) g.text(font, text, cx1 + 2, y + 3, Theme.ACCENT, false);
		return y + 16;
	}

	// ---------------------------------------------------------------- keybinds

	private List<KeyEntry> keyEntries() {
		var options = Minecraft.getInstance().options;
		return List.of(
				new KeyEntry(RezeClient.menuKey(), "RezeConfig", "Opens this menu."),
				new KeyEntry(RezeClient.zoomKey(), "Zoom", "Hold to zoom in (Zoom module)."),
				new KeyEntry(options.keySprint, "Sprint", "Used by Toggle Sprint."),
				new KeyEntry(options.keyShift, "Sneak", "Used by Toggle Sneak."));
	}

	private int drawKeybinds(GuiGraphicsExtractor g, int mx, int my, Font font, int y0) {
		int y = heading(g, font, y0, "Reze Client");
		for (KeyEntry e : keyEntries()) {
			int bottom = y + 32;
			if (bottom > cy1 && y < cy2) {
				boolean hover = Draw.inside(mx, my, cx1, y, cx2, bottom) && my >= cy1 && my < cy2;
				Draw.rounded(g, cx1, y, cx2, bottom, 6, hover ? Theme.CARD_HOVER : Theme.CARD);
				int mid = (y + bottom) / 2;
				g.text(font, e.label(), cx1 + 10, mid - 9, Theme.TEXT, false);
				boolean waiting = listening == e.key();
				String keyText = waiting ? "> press a key <" : e.key().getTranslatedKeyMessage().getString();
				int bw = Math.max(86, font.width(keyText) + 18);
				int right = cx2 - 10;
				int bx = right - bw;
				int textW = bx - cx1 - 20 - (e.key().isDefault() ? 0 : font.width("Reset") + 10);
				g.text(font, Draw.ellipsize(e.description(), textW), cx1 + 10, mid + 2, Theme.MUTED, false);
				boolean bh = Draw.inside(mx, my, bx, mid - 9, right, mid + 9);
				Draw.roundedBordered(g, bx, mid - 9, right, mid + 9, 5, bh ? Theme.CARD_HOVER : Theme.FIELD, waiting ? Theme.ACCENT : Theme.BORDER);
				g.centeredText(font, keyText, (bx + right) / 2, mid - 4, waiting ? Theme.ACCENT : Theme.TEXT);
				KeyMapping key = e.key();
				addClipped(bx, mid - 9, right, mid + 9, () -> listening = key);

				if (!key.isDefault() && !waiting) {
					String reset = "Reset";
					int rw = font.width(reset);
					int rx = bx - 10 - rw;
					boolean rh = Draw.inside(mx, my, rx - 3, mid - 7, rx + rw + 3, mid + 7);
					g.text(font, reset, rx, mid - 4, rh ? Theme.ACCENT_HOVER : Theme.MUTED, false);
					addClipped(rx - 3, mid - 7, rx + rw + 3, mid + 7, () -> bind(key, key.getDefaultKey()));
				}
			}
			y = bottom + 6;
		}
		if (y > cy1 && y < cy2) {
			g.text(font, "Click a key, then press the new one. Backspace clears it, Esc cancels.", cx1 + 2, y + 4, Theme.MUTED, false);
		}
		return y + 18;
	}

	private void bind(KeyMapping key, InputConstants.Key value) {
		key.setKey(value);
		KeyMapping.resetMapping();
		Minecraft.getInstance().options.save();
		listening = null;
	}

	// ---------------------------------------------------------------- themes

	private int drawThemes(GuiGraphicsExtractor g, int mx, int my, Font font, int y0) {
		int y = heading(g, font, y0, "Colour theme");
		int cols = Math.max(1, Math.min(4, (cx2 - cx1 + GAP) / (110 + GAP)));
		int cw = (cx2 - cx1 - GAP * (cols - 1)) / cols;
		int ch = 64;
		for (int i = 0; i < Theme.PRESETS.length; i++) {
			Theme.Preset p = Theme.PRESETS[i];
			int x = cx1 + (i % cols) * (cw + GAP);
			int ty = y + (i / cols) * (ch + GAP);
			if (ty + ch < cy1 || ty > cy2) continue;
			boolean active = Theme.current() == i;
			boolean hover = Draw.inside(mx, my, x, ty, x + cw, ty + ch) && my >= cy1 && my < cy2;
			Draw.roundedBordered(g, x, ty, x + cw, ty + ch, 8, p.panel() | 0xFF000000, active ? p.accent() : hover ? 0x55FFFFFF : Theme.BORDER);
			// a tiny preview of the menu in this theme
			Draw.rounded(g, x + 6, ty + 6, x + 26, ty + 42, 4, p.sidebar());
			Draw.rounded(g, x + 9, ty + 10, x + 23, ty + 14, 2, p.accent());
			Draw.rounded(g, x + 9, ty + 18, x + 23, ty + 21, 1, p.muted());
			Draw.rounded(g, x + 9, ty + 25, x + 23, ty + 28, 1, p.muted());
			Draw.rounded(g, x + 32, ty + 6, x + cw - 6, ty + 22, 4, p.card());
			Draw.rounded(g, x + cw - 24, ty + 10, x + cw - 10, ty + 18, 4, p.accent());
			Draw.rounded(g, x + 32, ty + 26, x + cw - 6, ty + 42, 4, p.card());
			g.text(font, p.name(), x + 8, ty + 49, p.text(), false);
			if (active) g.text(font, "*", x + cw - 12, ty + 49, p.accent(), false);
			int index = i;
			addClipped(x, ty, x + cw, ty + ch, () -> {
				prefs().setTheme(index);
				changed();
			});
		}
		int rows = (Theme.PRESETS.length + cols - 1) / cols;
		y += rows * (ch + GAP) + 6;
		if (y > cy1 && y < cy2) {
			g.text(font, "HUD text colours are set on each HUD mod's own page.", cx1 + 2, y + 2, Theme.MUTED, false);
		}
		return y + 16;
	}

	// ---------------------------------------------------------------- preferences

	private int drawPreferences(GuiGraphicsExtractor g, int mx, int my, Font font, int y0) {
		int y = heading(g, font, y0, "RezeConfig");
		for (Setting<?> s : prefs().menuSettings()) y = settingRow(g, s, PREF_HELP.get(s.id), y, mx, my, font);
		y += 6;
		y = heading(g, font, y, "HUD editor");
		for (Setting<?> s : prefs().hudSettings()) y = settingRow(g, s, PREF_HELP.get(s.id), y, mx, my, font);
		return y;
	}

	// ---------------------------------------------------------------- input

	/** Adds a click area limited to the visible part of the scrolling content. */
	private void addClipped(int x1, int y1, int x2, int y2, Runnable action) {
		int top = Math.max(y1, cy1);
		int bottom = Math.min(y2, cy2);
		if (bottom > top) regions.add(new Region(x1, top, x2, bottom, action));
	}

	private void dragTo(double mx) {
		if (dragging == null) return;
		Setting.Number n = dragging.setting();
		double t = (mx - dragging.x1()) / Math.max(1, dragging.x2() - dragging.x1());
		t = Math.max(0, Math.min(1, t));
		n.set((int) Math.round(n.min + t * (n.max - n.min)));
		changed();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (listening != null) {
			bind(listening, InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}
		if (!event.isLeftMouse()) return super.mouseClicked(event, doubleClick);
		double mx = event.x();
		double my = event.y();
		searchFocused = false;
		for (int i = regions.size() - 1; i >= 0; i--) {
			Region r = regions.get(i);
			if (Draw.inside(mx, my, r.x1(), r.y1(), r.x2(), r.y2())) {
				r.action().run();
				if (dragging != null) dragTo(mx);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) {
			dragTo(event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int view = cy2 - cy1;
		scrollTarget = Math.max(0, Math.min(Math.max(0, contentHeight - view), scrollTarget - scrollY * 30));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (listening != null) {
			if (key == InputConstants.KEY_ESCAPE) listening = null;
			else if (key == InputConstants.KEY_BACKSPACE || key == InputConstants.KEY_DELETE) bind(listening, InputConstants.UNKNOWN);
			else bind(listening, InputConstants.Type.KEYBOARD.getOrCreate(key));
			return true;
		}
		if (searchFocused) {
			if (key == InputConstants.KEY_BACKSPACE && !query.isEmpty()) {
				query = query.substring(0, query.length() - 1);
				scrollTarget = 0;
				return true;
			}
			if (key == InputConstants.KEY_ESCAPE) {
				if (!query.isEmpty()) query = "";
				else searchFocused = false;
				return true;
			}
		}
		if (key == InputConstants.KEY_ESCAPE && open != null) {
			open = null;
			scrollTarget = 0;
			return true;
		}
		if (!searchFocused && prefs().keyCloses.get() && RezeClient.menuKey().matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (listening != null) return true;
		if (!searchFocused) {
			// typing anywhere starts a search of the mods
			if (!event.isAllowedChatCharacter() || open != null) return false;
			if (page != Page.MODS) goTo(Page.MODS);
			searchFocused = true;
		}
		if (query.length() < 32 && event.isAllowedChatCharacter()) {
			query += event.codepointAsString();
			scrollTarget = 0;
		}
		return true;
	}

	@Override
	public void removed() {
		lastPage = page;
		lastCategory = category;
		closedAt = System.currentTimeMillis();
		RezeClient.modules().save();
		super.removed();
	}
}
