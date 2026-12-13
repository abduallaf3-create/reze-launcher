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

	public void render(GuiGraphicsExtractor g, boolean editing) {
		if (!editing && !visible()) return;
		int pad = background.get() ? 4 : 0;
		float s = scaleFactor();
		int w = Math.round((contentWidth() + pad * 2) * s);
		int h = Math.round((contentHeight() + pad * 2) * s);
		int sw = g.guiWidth();
		int sh = g.guiHeight();
		int x = Math.max(0, Math.min(sw - w, Math.round(fx * sw)));
		int y = Math.max(0, Math.min(sh - h, Math.round(fy * sh)));
		lastX = x;
		lastY = y;
		lastW = w;
		lastH = h;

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

	protected void text(GuiGraphicsExtractor g, String text, int x, int y) {
		g.text(Draw.font(), text, x, y, textColor.get(), shadow.get());
	}

	protected void text(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		g.text(Draw.font(), text, x, y, color, shadow.get());
	}

	@Override
	public JsonObject save() {
		JsonObject json = super.save();
		json.addProperty("x", fx);
		json.addProperty("y", fy);
		return json;
	}

	@Override
	public void load(JsonObject json) {
		super.load(json);
		if (json.has("x")) fx = json.get("x").getAsFloat();
		if (json.has("y")) fy = json.get("y").getAsFloat();
	}
}
