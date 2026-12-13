package dev.reze.client.hud;

import com.google.gson.JsonObject;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.reze.client.module.Category;
import dev.reze.client.module.Module;
import dev.reze.client.module.Setting;
import dev.reze.client.util.Draw;

/** A module that draws something on the in-game HUD and can be moved in the HUD editor. */
public abstract class HudModule extends Module {
	/** Top-left position as a fraction of the screen, so layouts survive resizing. */
	public float fx;
	public float fy;
	/** False until the player moves it; unplaced top-corner elements stack automatically. */
	public boolean placed;

	protected final Setting.Bool background = add(new Setting.Bool("background", "Background", true));
	protected final Setting.Color textColor = add(new Setting.Color("color", "Text colour", 0xFFFFFFFF));
	protected final Setting.Bool shadow = add(new Setting.Bool("shadow", "Text shadow", true));
	protected final Setting.Number scale = add(new Setting.Number("scale", "Size", 100, 50, 200, "%"));

	/** Last drawn box in screen pixels, used by the editor for hit testing. */
	public int lastX;
	public int lastY;
	public int lastW;
	public int lastH;

	protected HudModule(String id, String name, String description, String glyph, boolean on, float fx, float fy) {
		super(id, name, description, Category.HUD, glyph, on);
		this.fx = fx;
		this.fy = fy;
	}

	/** Size of the content at scale 1, before padding. */
	protected abstract int contentWidth();

	protected abstract int contentHeight();

	/** Draws the content with its top-left at (0, 0) in the already-scaled pose. */
	protected abstract void drawContent(GuiGraphicsExtractor g);

	/** Whether there is anything to show right now (editor always shows a preview). */
	protected boolean visible() {
		return true;
	}

	public float scaleFactor() {
		return scale.get() / 100f;
	}

	/** Whether this element joins the automatic stack in its top corner. */
	public boolean autoStack() {
		return !placed && fy < 0.3f;
	}

	public boolean rightSide() {
		return fx > 0.5f;
	}

	public boolean shouldDraw(boolean editing) {
		return editing || visible();
	}

	/** Width and height on screen, including padding and scale. */
	public int[] size() {
		int pad = background.get() ? 4 : 0;
		float s = scaleFactor();
		return new int[] {Math.round((contentWidth() + pad * 2) * s), Math.round((contentHeight() + pad * 2) * s)};
	}

	public void render(GuiGraphicsExtractor g, boolean editing) {
		int[] sz = size();
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		int x = Math.max(0, Math.min(sw - sz[0], Math.round(fx * sw)));
		int y = Math.max(0, Math.min(sh - sz[1], Math.round(fy * sh)));
		renderAt(g, x, y);
	}

	public void renderAt(GuiGraphicsExtractor g, int x, int y) {
		int pad = background.get() ? 4 : 0;
		float s = scaleFactor();
		int[] sz = size();
		lastX = x;
		lastY = y;
		lastW = sz[0];
		lastH = sz[1];

		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(s);
		if (background.get()) {
			Draw.rounded(g, 0, 0, contentWidth() + pad * 2, contentHeight() + pad * 2, 4, 0x8C0E0B0D);
		}
		g.pose().translate(pad, pad);
		drawContent(g);
		g.pose().popMatrix();
	}

	/** Draws every enabled element, stacking the unplaced ones in the top corners. */
	public static void renderAll(GuiGraphicsExtractor g, java.util.List<HudModule> all, boolean editing) {
		int left = 3;
		int right = 3;
		int sw = g.guiWidth();
		for (HudModule h : all) {
			if (!h.isEnabled() || !h.shouldDraw(editing)) continue;
			if (h.autoStack()) {
				int[] sz = h.size();
				if (h.rightSide()) {
					h.renderAt(g, sw - sz[0] - 3, right);
					right += sz[1] + 2;
				} else {
					h.renderAt(g, 3, left);
					left += sz[1] + 2;
				}
			} else {
				h.render(g, editing);
			}
		}
	}

	protected void text(GuiGraphicsExtractor g, String text, int x, int y) {
		g.text(Draw.font(), text, x, y, textColor.get(), shadow.get());
	}

	protected void text(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		g.text(Draw.font(), text, x, y, color, shadow.get());
	}

	@Override
	public JsonObject save() {
		JsonObject json = super.save();
		if (placed) {
			json.addProperty("x", fx);
			json.addProperty("y", fy);
		}
		return json;
	}

	@Override
	public void load(JsonObject json) {
		super.load(json);
		if (json.has("x") && json.has("y")) {
			fx = json.get("x").getAsFloat();
			fy = json.get("y").getAsFloat();
			placed = true;
		}
	}
}
