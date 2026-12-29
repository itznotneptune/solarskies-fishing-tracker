// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Vanilla buttons (keyboard, narration, tooltips) drawn in the Solar look. */
class SolarButton extends Button {
	static final int H = 16;
	private boolean primary, danger;

	/** As wide as its label. */
	SolarButton(Component label, OnPress press) {
		this(label, Minecraft.getInstance().font.width(label) + 14, press);
	}

	SolarButton(Component label, int width, OnPress press) {
		super(0, 0, width, H, label, press, DEFAULT_NARRATION);
	}

	/** The screen's main action. */
	SolarButton primary() { primary = true; return this; }

	/** Deletes something. */
	SolarButton danger() { danger = true; return this; }

	SolarButton enabled(boolean on) { active = on; return this; }

	SolarButton tip(Component text) { setTooltip(Tooltip.create(text)); return this; }

	@Override
	protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
		boolean hot = active && isHoveredOrFocused();
		int fill = !active ? Draw.CARD : primary ? (hot ? 0xFFFFC163 : Draw.ACCENT) : hot ? Draw.CONTROL_HOVER : Draw.CONTROL;
		int border = !active ? Draw.BORDER : hot ? (primary ? Draw.TEXT : danger ? Draw.BAD : Draw.ACCENT) : primary ? Draw.ACCENT_DIM : Draw.CONTROL_BORDER;
		Draw.panel(g, getX(), getY(), getRight(), getBottom(), fill, border);
		Font font = Minecraft.getInstance().font;
		String text = clip(font, getMessage().getString(), width - 4);
		g.text(font, text, getX() + (width - font.width(text)) / 2, getY() + (height - 8) / 2,
				!active ? Draw.FAINT : primary ? Draw.DARK : danger ? Draw.BAD : Draw.TEXT, false);
	}

	static String clip(Font font, String text, int width) {
		return font.width(text) <= width ? text : font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
	}

	/** An on/off switch. Its message says what it switches and its state, for narration. */
	static final class Toggle extends SolarButton {
		private final boolean on;

		Toggle(Component message, boolean on, Runnable flip) {
			super(message, 24, b -> flip.run());
			this.on = on;
			setHeight(12);
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
			int x = getX(), y = getY();
			if (active && isHoveredOrFocused()) Draw.pill(g, x - 1, y - 1, x + 25, y + 13, Draw.TEXT);
			Draw.pill(g, x, y, x + 24, y + 12, on && active ? Draw.ACCENT : 0xFF45426B);
			int knob = x + (on ? 14 : 2);
			Draw.pill(g, knob, y + 2, knob + 8, y + 10, active ? 0xFFFFF4E0 : Draw.MUTED); // not pure white: some server resource packs hide white shapes
		}
	}

	/** A sidebar entry, as tall as its full name needs. */
	static final class Nav extends SolarButton {
		private final boolean selected;
		private final int indent;
		private final List<FormattedCharSequence> lines;

		Nav(Component label, int width, int indent, boolean selected, Runnable open) {
			super(label, width, b -> open.run());
			this.selected = selected;
			this.indent = indent;
			lines = Minecraft.getInstance().font.split(label, width - 10 - indent);
			setHeight(H + 10 * (Math.max(1, lines.size()) - 1));
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float delta) {
			int x = getX(), y = getY();
			boolean hot = isHoveredOrFocused();
			if (selected || hot) Draw.round(g, x, y, getRight(), getBottom(), selected ? Draw.SELECTED : Draw.CARD_HOVER);
			if (selected) g.fill(x, y + 2, x + 2, getBottom() - 2, Draw.ACCENT);
			Font font = Minecraft.getInstance().font;
			for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + 7 + indent, y + 4 + i * 10, selected || hot ? Draw.TEXT : Draw.MUTED, false);
		}
	}
}
