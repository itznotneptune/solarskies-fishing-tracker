// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The Solar look, shared with Solar Slayers: dark night-sky panels, a warm accent and soft rounded corners. */
public final class Draw {
	public static final int ACCENT = 0xFFF2A541;
	public static final int ACCENT_DIM = 0xFF9C6A2A;
	public static final int PANEL = 0xF0131226;
	public static final int SIDEBAR = 0xF01A1833;
	public static final int CARD = 0xFF201E3C;
	public static final int CARD_HOVER = 0xFF29274C;
	public static final int SELECTED = 0xFF2E2B55;
	public static final int BORDER = 0xFF35325C;
	public static final int FIELD = 0xFF0D0C1B;
	public static final int CONTROL = 0xFF2F2C54;
	public static final int CONTROL_HOVER = 0xFF3A3768;
	public static final int CONTROL_BORDER = 0xFF4D497F;
	// Text colours are vanilla colour codes only: server resource packs recolour other values in their text shaders.
	public static final int TEXT = 0xFFFFFFFF;   // &f
	public static final int MUTED = 0xFFAAAAAA;  // &7
	public static final int FAINT = 0xFF555555;  // &8
	public static final int DARK = 0xFF000000;   // &0
	public static final int GOOD = 0xFF55FF55;   // &a
	public static final int BAD = 0xFFFF5555;    // &c
	public static final int GOLD = 0xFFFFAA00;   // &6

	private Draw() {}

	/** A filled rectangle with 1px-cut corners, which reads as rounded at GUI scale. */
	public static void round(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		if (x2 - x1 < 3 || y2 - y1 < 3) {
			g.fill(x1, y1, x2, y2, color);
			return;
		}
		g.fill(x1 + 1, y1, x2 - 1, y2, color);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	/** Rounded panel with a 1px border. */
	public static void panel(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int fill, int border) {
		round(g, x1, y1, x2, y2, border);
		round(g, x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
	}

	/** Pill-shaped bar (toggle tracks). */
	public static void pill(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		if (y2 - y1 <= 4) {
			round(g, x1, y1, x2, y2, color);
			return;
		}
		g.fill(x1 + 2, y1, x2 - 2, y2, color);
		g.fill(x1 + 1, y1 + 1, x1 + 2, y2 - 1, color);
		g.fill(x2 - 2, y1 + 1, x2 - 1, y2 - 1, color);
		g.fill(x1, y1 + 2, x1 + 1, y2 - 2, color);
		g.fill(x2 - 1, y1 + 2, x2, y2 - 2, color);
	}
}
