package dev.reze.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.reze.client.module.Setting;
import dev.reze.client.util.Draw;

/** A HUD element that shows a label and a value on one line, like "FPS 144". */
public abstract class TextHud extends HudModule {
	protected final Setting.Bool showLabel = add(new Setting.Bool("label", "Show label", true));

	protected TextHud(String id, String name, String description, String glyph, boolean on, float fx, float fy) {
		super(id, name, description, glyph, on, fx, fy);
	}

	/** Short label shown before the value. */
	protected abstract String label();

	/** The live value, or null to hide the element. */
	protected abstract String value();

	/** Shown in the HUD editor when there is no live value. */
	protected String preview() {
		return "--";
	}

	private String line() {
		String v = value();
		if (v == null) v = preview();
		return showLabel.get() ? label() + "  " + v : v;
	}

	@Override
	protected boolean visible() {
		return value() != null;
	}

	@Override
	protected int contentWidth() {
		return Draw.font().width(line());
	}

	@Override
	protected int contentHeight() {
		return Draw.font().lineHeight - 1;
	}

	@Override
	protected void drawContent(GuiGraphicsExtractor g) {
		String v = value();
		if (v == null) v = preview();
		if (showLabel.get()) {
			String l = label() + "  ";
			text(g, l, 0, 0, Draw.withAlpha(textColor.get(), 0xB0));
			text(g, v, Draw.font().width(l), 0);
		} else {
			text(g, v, 0, 0);
		}
	}
}
