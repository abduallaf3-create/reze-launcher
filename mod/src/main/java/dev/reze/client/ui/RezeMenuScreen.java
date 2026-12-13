package dev.reze.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import dev.reze.client.RezeClient;
import dev.reze.client.module.Category;
import dev.reze.client.module.Module;
import dev.reze.client.module.Setting;
import dev.reze.client.util.Draw;
import dev.reze.client.util.Theme;

/** The Right Shift menu: categories on the left, module cards on the right. */
public final class RezeMenuScreen extends Screen {
	private static final int SIDEBAR = 120;
	private static final int CARD_H = 42;
	private static final int GAP = 8;

	/** Remembered between openings. */
	private static Category selected;

	private record Region(int x1, int y1, int x2, int y2, Runnable action) {}

	private record Slider(Setting.Number setting, int x1, int x2) {}

	private final List<Region> regions = new ArrayList<>();
	private final List<Slider> sliders = new ArrayList<>();
	private String query = "";
	private boolean searchFocused;
	private double scroll;
	private double scrollTarget;
	private int contentHeight;
	private Module open;
	private Slider dragging;

	// layout, recomputed every frame
	private int px, py, pw, ph, cx1, cy1, cx2, cy2;

	public RezeMenuScreen() {
		super(Component.literal("Reze"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private List<Module> visibleModules() {
		String q = query.toLowerCase(Locale.ROOT).trim();
		List<Module> out = new ArrayList<>();
		for (Module m : RezeClient.modules().modules()) {
			if (!q.isEmpty()) {
				if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)) out.add(m);
			} else if (selected == null || m.category == selected) {
				out.add(m);
			}
		}
		return out;
	}

	private void layout() {
		pw = Math.min(620, width - 24);
		ph = Math.min(380, height - 24);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		cx1 = px + SIDEBAR + 14;
		cx2 = px + pw - 14;
		cy1 = py + 46;
		cy2 = py + ph - 12;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		regions.clear();
		sliders.clear();
		layout();
		int mx = g.mouseX();
		int my = g.mouseY();
		Font font = Draw.font();

		g.fill(0, 0, width, height, Theme.SCRIM);
		Draw.roundedBordered(g, px, py, px + pw, py + ph, 10, Theme.PANEL, Theme.BORDER);

		drawSidebar(g, mx, my, font);

		if (open != null) {
			drawSettings(g, mx, my, font);
			return;
		}

		// header
		String title = query.isBlank() ? (selected == null ? "Everything" : selected.label) : "Search";
		List<Module> mods = visibleModules();
		g.text(font, title, cx1, py + 14, Theme.TEXT, false);
		g.text(font, mods.size() + (mods.size() == 1 ? " module" : " modules"), cx1, py + 26, Theme.MUTED, false);

		int sw = Math.min(150, (cx2 - cx1) / 2);
		int sx1 = cx2 - sw;
		int sy1 = py + 14;
		Draw.roundedBordered(g, sx1, sy1, cx2, sy1 + 20, 10, 0xFF1A1418, searchFocused ? Theme.ACCENT : Theme.BORDER);
		String shown = query.isEmpty() && !searchFocused ? "Search modules" : query;
		boolean caret = searchFocused && (System.currentTimeMillis() / 500) % 2 == 0;
		g.text(font, Draw.ellipsize(shown, sw - 20) + (caret ? "_" : ""), sx1 + 9, sy1 + 6, query.isEmpty() && !searchFocused ? Theme.MUTED : Theme.TEXT, false);
		regions.add(new Region(sx1, sy1, cx2, sy1 + 20, () -> searchFocused = true));

		// cards
		scroll += (scrollTarget - scroll) * 0.35;
		int cols = (cx2 - cx1) >= 300 ? 2 : 1;
		int cw = (cx2 - cx1 - GAP * (cols - 1)) / cols;
		int rows = (mods.size() + cols - 1) / cols;
		contentHeight = rows * (CARD_H + GAP);
		g.enableScissor(cx1 - 2, cy1, cx2 + 2, cy2);
		for (int i = 0; i < mods.size(); i++) {
			Module m = mods.get(i);
			int x = cx1 + (i % cols) * (cw + GAP);
			int y = cy1 + (i / cols) * (CARD_H + GAP) - (int) scroll;
			if (y + CARD_H < cy1 || y > cy2) continue;
			drawCard(g, m, x, y, cw, mx, my, font);
		}
		g.disableScissor();

		if (mods.isEmpty()) {
			g.centeredText(font, "Nothing matches \"" + query + "\"", (cx1 + cx2) / 2, cy1 + 40, Theme.MUTED);
		}
		// scrollbar
		int view = cy2 - cy1;
		if (contentHeight > view) {
			int barH = Math.max(20, view * view / contentHeight);
			int barY = cy1 + (int) ((view - barH) * (scroll / Math.max(1, contentHeight - view)));
			Draw.rounded(g, cx2 + 5, barY, cx2 + 8, barY + barH, 1, 0x55FFFFFF);
		}
	}

	private void drawSidebar(GuiGraphicsExtractor g, int mx, int my, Font font) {
		int sx2 = px + SIDEBAR;
		Draw.rounded(g, px + 1, py + 1, sx2, py + ph - 1, 9, Theme.SIDEBAR);
		g.fill(sx2 - 9, py + 1, sx2, py + ph - 1, Theme.SIDEBAR);
		g.verticalLine(sx2, py + 1, py + ph - 2, Theme.BORDER);

		// wordmark
		g.pose().pushMatrix();
		g.pose().translate(px + 14, py + 13);
		g.pose().scale(2f);
		g.text(font, "REZE", 0, 0, Theme.TEXT, false);
		g.pose().popMatrix();
		Draw.rounded(g, px + 14 + font.width("REZE") * 2 + 4, py + 13, px + 14 + font.width("REZE") * 2 + 10, py + 19, 3, Theme.ACCENT);
		g.text(font, "CLIENT", px + 14, py + 32, Theme.MUTED, false);

		int y = py + 46;
		y = sidebarItem(g, mx, my, font, y, null, "All modules", "=");
		for (Category c : Category.values()) {
			y = sidebarItem(g, mx, my, font, y, c, c.label, c.glyph);
		}

		int by = py + ph - 30;
		boolean hover = Draw.inside(mx, my, px + 10, by, sx2 - 10, by + 22);
		Draw.rounded(g, px + 10, by, sx2 - 10, by + 22, 6, hover ? 0xFFF43F5E : Theme.ACCENT);
		g.centeredText(font, "Edit HUD layout", (px + sx2) / 2, by + 7, 0xFFFFFFFF);
		regions.add(new Region(px + 10, by, sx2 - 10, by + 22, () -> Minecraft.getInstance().setScreenAndShow(new HudEditorScreen(true))));
	}

	private int sidebarItem(GuiGraphicsExtractor g, int mx, int my, Font font, int y, Category c, String label, String glyph) {
		int x1 = px + 8;
		int x2 = px + SIDEBAR - 8;
		boolean active = query.isBlank() && selected == c;
		boolean hover = Draw.inside(mx, my, x1, y, x2, y + 20);
		if (active) {
			Draw.rounded(g, x1, y, x2, y + 20, 6, Theme.ACCENT_SOFT);
			Draw.rounded(g, x1, y + 5, x1 + 3, y + 15, 1, Theme.ACCENT);
		} else if (hover) {
			Draw.rounded(g, x1, y, x2, y + 20, 6, 0x14FFFFFF);
		}
		g.text(font, glyph, x1 + 9, y + 6, active ? Theme.ACCENT : Theme.MUTED, false);
		g.text(font, label, x1 + 22, y + 6, active ? Theme.TEXT : 0xFFD6C6CD, false);
		int count = 0;
		for (Module m : RezeClient.modules().modules()) if (c == null || m.category == c) count++;
		String n = String.valueOf(count);
		g.text(font, n, x2 - 6 - font.width(n), y + 6, Theme.MUTED, false);
		regions.add(new Region(x1, y, x2, y + 20, () -> {
			selected = c;
			query = "";
			searchFocused = false;
			scrollTarget = 0;
		}));
		return y + 21;
	}

	private void drawCard(GuiGraphicsExtractor g, Module m, int x, int y, int w, int mx, int my, Font font) {
		boolean hover = Draw.inside(mx, my, x, y, x + w, y + CARD_H) && my >= cy1 && my < cy2;
		boolean on = m.isEnabled();
		m.anim += ((on ? 1f : 0f) - m.anim) * 0.3f;
		int fill = on ? Theme.CARD_ON : hover ? Theme.CARD_HOVER : Theme.CARD;
		Draw.roundedBordered(g, x, y, x + w, y + CARD_H, 8, fill, on ? 0x66E11D48 : Theme.BORDER);

		int bx = x + 9;
		int by = y + 9;
		Draw.rounded(g, bx, by, bx + 24, by + 24, 6, on ? Theme.ACCENT : 0xFF2E242A);
		g.centeredText(font, m.glyph, bx + 12, by + 8, on ? 0xFFFFFFFF : 0xFFCDBCC4);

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
		}
		if (m.toggleable()) {
			addClipped(x, y, x + w, y + CARD_H, () -> {
				m.toggle();
				RezeClient.modules().markDirty();
			});
		} else if (hasSettings) {
			addClipped(x, y, x + w, y + CARD_H, () -> open = m);
		}
		if (hasSettings) {
			boolean dh = Draw.inside(mx, my, dotsX - 3, y + 12, dotsX + 11, y + 30);
			if (dh) Draw.rounded(g, dotsX - 3, y + 12, dotsX + 11, y + 30, 4, 0x22FFFFFF);
			g.text(font, "...", dotsX, y + 15, dh ? Theme.TEXT : Theme.MUTED, false);
			addClipped(dotsX - 3, y + 12, dotsX + 11, y + 30, () -> open = m);
		}
	}

	/** Adds a click area limited to the visible part of the scrolling list. */
	private void addClipped(int x1, int y1, int x2, int y2, Runnable action) {
		int top = Math.max(y1, cy1);
		int bottom = Math.min(y2, cy2);
		if (bottom > top) regions.add(new Region(x1, top, x2, bottom, action));
	}

	private void drawSettings(GuiGraphicsExtractor g, int mx, int my, Font font) {
		Module m = open;
		boolean backHover = Draw.inside(mx, my, cx1, py + 12, cx1 + 22, py + 34);
		Draw.rounded(g, cx1, py + 12, cx1 + 22, py + 34, 11, backHover ? 0x33FFFFFF : 0x1AFFFFFF);
		g.centeredText(font, "<", cx1 + 11, py + 19, Theme.TEXT);
		regions.add(new Region(cx1, py + 12, cx1 + 22, py + 34, () -> open = null));
		g.text(font, m.name, cx1 + 30, py + 14, Theme.TEXT, false);
		g.text(font, Draw.ellipsize(m.description, cx2 - cx1 - 100), cx1 + 30, py + 26, Theme.MUTED, false);
		if (m.toggleable()) {
			m.anim += ((m.isEnabled() ? 1f : 0f) - m.anim) * 0.3f;
			Draw.toggle(g, cx2 - 22, py + 18, m.isEnabled(), m.anim);
			regions.add(new Region(cx2 - 26, py + 14, cx2, py + 34, () -> {
				m.toggle();
				RezeClient.modules().markDirty();
			}));
		}

		int y = cy1 + 4;
		for (Setting<?> s : m.settings()) {
			int rowH = s instanceof Setting.Color ? 34 : 26;
			Draw.rounded(g, cx1, y, cx2, y + rowH - 4, 6, Theme.CARD);
			g.text(font, s.label, cx1 + 10, y + 8, Theme.TEXT, false);
			int right = cx2 - 10;
			int rowY = y;
			if (s instanceof Setting.Bool b) {
				Draw.toggle(g, right - 22, y + 5, b.get(), b.get() ? 1f : 0f);
				regions.add(new Region(cx1, y, cx2, y + rowH - 4, () -> {
					b.toggle();
					RezeClient.modules().markDirty();
				}));
			} else if (s instanceof Setting.Choice c) {
				String v = c.current();
				int vw = font.width(v);
				int x1 = right - vw - 28;
				g.text(font, "<", x1, y + 8, Theme.MUTED, false);
				g.text(font, v, x1 + 12, y + 8, Theme.ACCENT, false);
				g.text(font, ">", right - 6, y + 8, Theme.MUTED, false);
				regions.add(new Region(x1 - 4, y, x1 + 10, y + rowH - 4, () -> {
					c.cycle(-1);
					RezeClient.modules().markDirty();
				}));
				regions.add(new Region(x1 + 10, y, cx2, y + rowH - 4, () -> {
					c.cycle(1);
					RezeClient.modules().markDirty();
				}));
			} else if (s instanceof Setting.Number n) {
				String v = n.get() + " " + n.unit;
				int vw = font.width(v);
				int barX2 = right - vw - 10;
				int barX1 = barX2 - 110;
				float t = (float) (n.get() - n.min) / Math.max(1, n.max - n.min);
				Draw.rounded(g, barX1, y + 10, barX2, y + 13, 1, Theme.TRACK_OFF);
				Draw.rounded(g, barX1, y + 10, barX1 + (int) ((barX2 - barX1) * t), y + 13, 1, Theme.ACCENT);
				int knob = barX1 + (int) ((barX2 - barX1) * t);
				Draw.rounded(g, knob - 4, y + 7, knob + 4, y + 16, 4, 0xFFFFFFFF);
				g.text(font, v, right - vw, y + 8, Theme.MUTED, false);
				Slider sl = new Slider(n, barX1, barX2);
				sliders.add(sl);
				regions.add(new Region(barX1 - 4, y, barX2 + 4, y + rowH - 4, () -> dragging = sl));
			} else if (s instanceof Setting.Color col) {
				int size = 12;
				int x = right - Theme.SWATCHES.length * (size + 4);
				for (int c : Theme.SWATCHES) {
					int sx = x;
					Draw.rounded(g, sx, rowY + 9, sx + size, rowY + 9 + size, 3, c);
					if (col.get() == c) Draw.rounded(g, sx + 4, rowY + 13, sx + 8, rowY + 17, 2, c == 0xFFFFFFFF ? 0xFF111111 : 0xFFFFFFFF);
					regions.add(new Region(sx, rowY + 7, sx + size, rowY + 11 + size, () -> {
						col.set(c);
						RezeClient.modules().markDirty();
					}));
					x += size + 4;
				}
			} else if (s instanceof Setting.Action a) {
				String label = "Run";
				int bw = font.width(label) + 16;
				boolean h = Draw.inside(mx, my, right - bw, y + 3, right, y + 19);
				Draw.rounded(g, right - bw, y + 3, right, y + 19, 5, h ? 0xFFF43F5E : Theme.ACCENT);
				g.centeredText(font, label, right - bw / 2, y + 7, 0xFFFFFFFF);
				regions.add(new Region(right - bw, y + 3, right, y + 19, () -> a.get().run()));
			}
			y += rowH;
		}
		if (m instanceof dev.reze.client.hud.HudModule) {
			g.text(font, "Move this on screen with Edit HUD layout.", cx1 + 2, y + 4, Theme.MUTED, false);
		}
	}

	private void dragTo(double mx) {
		if (dragging == null) return;
		Setting.Number n = dragging.setting();
		double t = (mx - dragging.x1()) / Math.max(1, dragging.x2() - dragging.x1());
		t = Math.max(0, Math.min(1, t));
		n.set((int) Math.round(n.min + t * (n.max - n.min)));
		RezeClient.modules().markDirty();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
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
			return true;
		}
		if (key == InputConstants.KEY_RSHIFT && !searchFocused) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (!searchFocused) {
			// typing anywhere starts a search
			if (!event.isAllowedChatCharacter() || open != null) return false;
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
		RezeClient.modules().save();
		super.removed();
	}
}
