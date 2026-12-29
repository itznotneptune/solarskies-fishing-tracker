// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The small panel shown while playing. {@link TrackerScreen} draws it too, where it can be dragged. */
final class Hud {
	private static final int PAD = 6, ROW = 10;
	/** Where it was last drawn. */
	static int x, y, w, h;

	private Hud() {}

	static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (!FishTracker.store.hud || FishTracker.session.fish == 0 || mc.gui.hud.isHidden() || mc.gui.screen() instanceof TrackerScreen) return;
		panel(g, mc.font);
	}

	static void panel(GuiGraphicsExtractor g, Font font) {
		Stats s = FishTracker.session;
		String[][] rows = {
				{"Fish", Catch.format(s.fish)},
				{"Money", "$" + Catch.format(s.money)},
				{"Prestige XP", Catch.format(s.xp)},
				{"Fish/hour", s.perHour(s.fish)},
				{"Money/hour", s.activeMs < 60_000 ? "-" : "$" + s.perHour(s.money)},
		};
		String best = s.best == null ? null : s.best.name(), odds = s.best == null ? null : "1 in " + Catch.format(s.best.odds());
		w = 100;
		for (String[] r : rows) w = Math.max(w, font.width(r[0]) + 12 + font.width(r[1]));
		if (best != null) w = Math.max(w, font.width(best) + 12 + font.width(odds));
		w += 2 * PAD;
		h = 2 * PAD + 13 + rows.length * ROW + (best == null ? 0 : ROW + 3) - 2;
		x = (int) Math.round(clamp(FishTracker.store.hudX) * (g.guiWidth() - w));
		y = (int) Math.round(clamp(FishTracker.store.hudY) * (g.guiHeight() - h));

		Draw.panel(g, x, y, x + w, y + h, Draw.PANEL, Draw.BORDER);
		int left = x + PAD, right = x + w - PAD, ty = y + PAD;
		g.text(font, "Fishing", left, ty, Draw.GOLD, true);
		g.text(font, s.time(), right - font.width(s.time()), ty, Draw.MUTED, false);
		g.fill(left, ty + 10, right, ty + 11, Draw.ACCENT_DIM);
		ty += 13;
		for (String[] r : rows) {
			row(g, font, left, right, ty, r[0], Draw.MUTED, r[1], Draw.TEXT);
			ty += ROW;
		}
		if (best != null) row(g, font, left, right, ty + 3, best, s.best.color(), odds, Draw.GOLD);
	}

	static void row(GuiGraphicsExtractor g, Font font, int left, int right, int y, String a, int aColor, String b, int bColor) {
		g.text(font, a, left, y, aColor, false);
		g.text(font, b, right - font.width(b), y, bColor, false);
	}

	static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
}
