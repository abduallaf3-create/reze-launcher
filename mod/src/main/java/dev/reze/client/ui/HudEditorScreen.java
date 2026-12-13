package dev.reze.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import dev.reze.client.RezeClient;
import dev.reze.client.hud.HudModule;
import dev.reze.client.util.Draw;
import dev.reze.client.util.Theme;

/** Drag HUD elements around; scroll over one to resize it. */
public final class HudEditorScreen extends Screen {
	private static boolean open;

	private final boolean backToMenu;
	private HudModule dragging;
	private double grabX;
	private double grabY;

	public HudEditorScreen(boolean backToMenu) {
		super(Component.literal("Reze HUD"));
		this.backToMenu = backToMenu;
	}

	/** True while the editor is on screen, so the normal HUD pass skips drawing twice. */
	public static boolean isOpen() {
		return open;
	}

	@Override
	public void added() {
		super.added();
		open = true;
	}

	@Override
	public void removed() {
		open = false;
		RezeClient.modules().save();
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		// keep the world fully visible while arranging the HUD
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		Font font = Draw.font();
		int mx = g.mouseX();
		int my = g.mouseY();

		// faint centre guides
		if (RezeClient.modules().prefs().guides.get()) {
			g.fill(width / 2, 0, width / 2 + 1, height, 0x22FFFFFF);
			g.fill(0, height / 2, width, height / 2 + 1, 0x22FFFFFF);
		}

		HudModule.renderAll(g, RezeClient.modules().hud(), true);
		for (HudModule h : RezeClient.modules().hud()) {
			if (!h.isEnabled()) continue;
			boolean hover = h == dragging || Draw.inside(mx, my, h.lastX, h.lastY, h.lastX + h.lastW, h.lastY + h.lastH);
			int c = hover ? Theme.ACCENT : 0x66FFFFFF;
			g.outline(h.lastX - 1, h.lastY - 1, h.lastW + 2, h.lastH + 2, c);
			if (hover) {
				String label = h.name + "  " + Math.round(h.scaleFactor() * 100) + "%";
				int ly = h.lastY > 12 ? h.lastY - 11 : h.lastY + h.lastH + 3;
				g.text(font, label, h.lastX, ly, Theme.ACCENT, true);
			}
		}

		if (!RezeClient.modules().prefs().hints.get()) return;
		String hint = "Drag to move  -  Scroll to resize  -  Esc when done";
		int hw = font.width(hint) + 20;
		int hx = (width - hw) / 2;
		int hy = height - 34;
		Draw.rounded(g, hx, hy, hx + hw, hy + 18, 9, (Theme.PANEL & 0x00FFFFFF) | 0xCC000000);
		g.centeredText(font, hint, width / 2, hy + 5, Theme.TEXT);
	}

	private HudModule at(double mx, double my) {
		var list = RezeClient.modules().hud();
		for (int i = list.size() - 1; i >= 0; i--) {
			HudModule h = list.get(i);
			if (h.isEnabled() && Draw.inside(mx, my, h.lastX, h.lastY, h.lastX + h.lastW, h.lastY + h.lastH)) return h;
		}
		return null;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.isLeftMouse()) {
			dragging = at(event.x(), event.y());
			if (dragging != null) {
				grabX = event.x() - dragging.lastX;
				grabY = event.y() - dragging.lastY;
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging == null) return super.mouseDragged(event, dx, dy);
		double x = event.x() - grabX;
		double y = event.y() - grabY;
		// snap to screen edges and centre lines
		int snap = RezeClient.modules().prefs().snap.get() ? 4 : 0;
		if (Math.abs(x) < snap) x = 0;
		if (Math.abs(y) < snap) y = 0;
		if (Math.abs(x + dragging.lastW - width) < snap) x = width - dragging.lastW;
		if (Math.abs(y + dragging.lastH - height) < snap) y = height - dragging.lastH;
		if (Math.abs(x + dragging.lastW / 2.0 - width / 2.0) < snap) x = width / 2.0 - dragging.lastW / 2.0;
		dragging.placed = true;
		dragging.fx = (float) Math.max(0, Math.min(1, x / width));
		dragging.fy = (float) Math.max(0, Math.min(1, y / height));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (dragging != null) RezeClient.modules().markDirty();
		dragging = null;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		HudModule h = at(x, y);
		if (h == null) return false;
		var size = (dev.reze.client.module.Setting.Number) h.settings().stream()
				.filter(s -> s.id.equals("scale")).findFirst().orElseThrow();
		size.set(size.get() + (scrollY > 0 ? 10 : -10));
		RezeClient.modules().markDirty();
		return true;
	}

	@Override
	public void onClose() {
		if (backToMenu) Minecraft.getInstance().setScreenAndShow(new RezeConfigScreen());
		else super.onClose();
	}
}
