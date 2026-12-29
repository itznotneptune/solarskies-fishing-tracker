// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;

/** The tracker's window, with the frame of the Chat Tabs settings: logo on top, sidebar, scrolling cards and a footer. */
final class TrackerScreen extends Screen {
	private static final Identifier LOGO = Identifier.fromNamespaceAndPath(FishTracker.MOD_ID, "textures/gui/logo.png");
	private static final int LOGO_W = 59, LOGO_H = 24, HEADER = 32, FOOTER = 28, GAP = 4, PAD = 10;
	private static final String VERSION = "v" + FabricLoader.getInstance().getModContainer(FishTracker.MOD_ID)
			.map(m -> m.getMetadata().getVersion().getFriendlyString().replaceFirst("\\+.*", "")).orElse("?");

	private final boolean allTime;
	private int px, py, pw, ph, side, cx, cy, cw, ch;
	private int length;
	private double scroll;
	private boolean resetArmed, dragging;
	/** Only the small panel is shown, to drag it. */
	private boolean moving;

	TrackerScreen(boolean allTime) {
		super(Component.literal("SolarSkies Fishing Tracker"));
		this.allTime = allTime;
	}

	private Stats stats() { return allTime ? FishTracker.store.allTime : FishTracker.session; }

	@Override
	protected void init() {
		if (moving) return;
		pw = Math.min(560, width - 16);
		ph = Math.min(340, height - 16);
		px = (width - pw) / 2;
		py = (height - ph) / 2;
		side = pw < 400 ? 74 : 112;
		cx = px + side + 8;
		cy = py + HEADER + 6;
		cw = pw - side - 16;
		ch = ph - HEADER - FOOTER - 12;
		nav("Session", 0, false);
		nav("All time", 1, true);

		int by = py + ph - FOOTER + 6;
		SolarButton done = new SolarButton(Component.literal("Done"), b -> onClose()).primary();
		done.setPosition(px + pw - 8 - done.getWidth(), by);
		SolarButton reset = new SolarButton(Component.literal(resetArmed ? "Click again to reset" : allTime ? "Reset all time" : "Reset session"), b -> reset()).danger();
		reset.setPosition(done.getX() - GAP - reset.getWidth(), by);
		boolean on = FishTracker.store.hud;
		SolarButton hud = new SolarButton.Toggle(Component.literal("Show on screen: " + (on ? "On" : "Off")), on, () -> {
			FishTracker.store.hud = !on;
			FishTracker.store.save();
			rebuildWidgets();
		});
		hud.setPosition(px + 10, by + 2);
		addRenderableWidget(hud);
		if (on) {
			SolarButton move = new SolarButton(Component.literal("Move panel"), b -> setMoving(true));
			move.setPosition(px + side + 8, by);
			addRenderableWidget(move);
		}
		addRenderableWidget(reset);
		addRenderableWidget(done);
	}

	private void nav(String label, int index, boolean target) {
		SolarButton b = new SolarButton.Nav(Component.literal(label), side - 8, 0, target == allTime, () -> { if (target != allTime) minecraft.setScreen(new TrackerScreen(target)); });
		b.setPosition(px + 5, py + HEADER + 6 + index * (SolarButton.H + 2));
		addRenderableWidget(b);
	}

	/** Two clicks: totals can't be brought back. */
	private void reset() {
		if (resetArmed) {
			if (allTime) {
				FishTracker.store.allTime = new Stats();
				FishTracker.store.save();
			} else FishTracker.resetSession();
		}
		resetArmed = !resetArmed;
		rebuildWidgets();
	}

	private void setMoving(boolean on) {
		moving = on;
		rebuildWidgets();
	}

	/** Esc leaves the moving mode first. */
	@Override
	public void onClose() {
		if (moving) setMoving(false);
		else super.onClose();
	}

	@Override
	public boolean isPauseScreen() { return false; }

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (super.mouseClicked(e, doubleClick)) return true;
		return dragging = moving && e.x() >= Hud.x && e.x() < Hud.x + Hud.w && e.y() >= Hud.y && e.y() < Hud.y + Hud.h;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging) return super.mouseDragged(e, dx, dy);
		Store s = FishTracker.store;
		s.hudX = Hud.clamp(s.hudX + dx / Math.max(1, width - Hud.w));
		s.hudY = Hud.clamp(s.hudY + dy / Math.max(1, height - Hud.h));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging) FishTracker.store.save();
		dragging = false;
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll -= sy * 18;
		return true;
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		if (moving) {
			String hint = "Drag the panel. Press Esc when you're done.";
			g.drawString(font, hint, (width - font.width(hint)) / 2, height / 2 - 4, Draw.TEXT, true);
			Hud.panel(g, font);
			return;
		}
		int right = px + pw, bottom = py + ph;
		Draw.panel(g, px, py, right, bottom, Draw.PANEL, Draw.BORDER);
		g.fill(px + 1, py + HEADER, px + side, bottom - FOOTER, Draw.SIDEBAR);
		g.fill(px + side, py + HEADER, px + side + 1, bottom - FOOTER, Draw.BORDER);
		g.fill(px + 1, py + HEADER - 1, right - 1, py + HEADER, Draw.ACCENT_DIM);
		g.fill(px + 1, bottom - FOOTER, right - 1, bottom - FOOTER + 1, Draw.BORDER);

		g.blit(RenderPipelines.GUI_TEXTURED, LOGO, px + 8, py + 4, 0, 0, LOGO_W, LOGO_H, 256, 104, 256, 104);
		int x = px + 8 + LOGO_W + 7;
		g.drawString(font, "Fishing Tracker", x, py + 12, Draw.GOLD, true);
		g.drawString(font, VERSION, x + font.width("Fishing Tracker") + 6, py + 12, Draw.FAINT, false);
		String time = "Fished " + stats().time();
		if (pw >= 400) g.drawString(font, time, right - 10 - font.width(time), py + 12, Draw.MUTED, false);
		g.drawString(font, "Panel", px + 40, bottom - FOOTER + 10, Draw.MUTED, false);

		scroll = Math.max(0, Math.min(scroll, length - ch));
		g.enableScissor(cx, cy, cx + cw, cy + ch);
		int top = cy - (int) scroll;
		length = content(g, top) - top - GAP;
		g.disableScissor();
		if (length > ch) {
			int thumb = Math.max(12, ch * ch / length), ty = cy + (int) ((ch - thumb) * Math.min(1, scroll / (length - ch)));
			Draw.round(g, cx + cw + 3, cy, cx + cw + 5, cy + ch, Draw.CARD);
			Draw.round(g, cx + cw + 3, ty, cx + cw + 5, ty + thumb, Draw.ACCENT_DIM);
		}
		super.render(g, mx, my, delta); // buttons
	}

	/** Draws the cards from {@code y} down and returns where they end. */
	private int content(GuiGraphics g, int y) {
		Stats s = stats();
		String[][] tiles = {
				{"Fish", Catch.format(s.fish), s.perHour(s.fish)},
				{"Money", "$" + Catch.format(s.money), (s.activeMs < 60_000 ? "" : "$") + s.perHour(s.money)},
				{"Prestige XP", Catch.format(s.xp), s.perHour(s.xp)},
				{"New finds", Catch.format(s.newFinds), null},
		};
		int cols = cw >= 340 ? 4 : 2, tw = (cw - GAP * (cols - 1)) / cols;
		for (int i = 0; i < tiles.length; i++) {
			int x = cx + i % cols * (tw + GAP), ty = y + i / cols * (42 + GAP);
			Draw.round(g, x, ty, x + tw, ty + 42, Draw.CARD);
			g.fill(x + 1, ty, x + tw - 1, ty + 1, Draw.ACCENT_DIM);
			g.drawString(font, tiles[i][0], x + 7, ty + 6, Draw.MUTED, false);
			g.drawString(font, tiles[i][1], x + 7, ty + 17, Draw.TEXT, false);
			if (tiles[i][2] != null) g.drawString(font, tiles[i][2] + "/hour", x + 7, ty + 29, Draw.GOLD, false);
		}
		y += (tiles.length / cols) * (42 + GAP);

		if (s.fish == 0) {
			Draw.round(g, cx, y, cx + cw, y + 24, Draw.CARD);
			g.drawString(font, SolarButton.clip(font, "No catches yet. Go fishing!", cw - 2 * PAD), cx + PAD, y + 8, Draw.MUTED, false);
			return y + 24 + GAP;
		}
		if (s.best != null) {
			y = heading(g, y, "Rarest catch");
			Draw.round(g, cx, y, cx + cw, y + 22, Draw.CARD);
			catchRow(g, y + 7, s.best, Draw.GOLD);
			y += 22 + GAP;
		}
		if (!s.rarities.isEmpty()) {
			y = heading(g, y, "Rarities");
			List<Map.Entry<String, Stats.Rarity>> list = s.rarities.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue().fish, a.getValue().fish)).toList();
			long total = list.stream().mapToLong(e -> e.getValue().fish).sum();
			int h = 6 + list.size() * 17;
			Draw.round(g, cx, y, cx + cw, y + h, Draw.CARD);
			int ry = y + 6, left = cx + PAD, right = cx + cw - PAD;
			for (Map.Entry<String, Stats.Rarity> e : list) {
				Stats.Rarity r = e.getValue();
				Hud.row(g, font, left, right, ry, e.getKey(), r.color, String.format(java.util.Locale.ROOT, "%s (%.1f%%)", Catch.format(r.fish), 100d * r.fish / total), Draw.TEXT);
				Draw.pill(g, left, ry + 10, right, ry + 13, Draw.FIELD);
				Draw.pill(g, left, ry + 10, left + Math.max(3, (int) ((right - left) * r.fish / total)), ry + 13, r.color);
				ry += 17;
			}
			y += h + GAP;
		}
		if (!allTime) {
			y = heading(g, y, "Recent catches");
			int h = 10 + FishTracker.recent.size() * 12;
			Draw.round(g, cx, y, cx + cw, y + h, Draw.CARD);
			int ry = y + 7;
			for (Catch c : FishTracker.recent) {
				catchRow(g, ry, c, Draw.MUTED);
				ry += 12;
			}
			y += h + GAP;
		}
		return y;
	}

	private int heading(GuiGraphics g, int y, String text) {
		g.drawString(font, text, cx + 2, y + 5, Draw.GOLD, false);
		return y + 17;
	}

	private void catchRow(GuiGraphics g, int y, Catch c, int oddsColor) {
		String odds = c.odds() > 0 ? "1 in " + Catch.format(c.odds()) : c.fish() + " fish", money = "$" + Catch.format(c.money());
		int left = cx + PAD, right = cx + cw - PAD, oddsX = right - font.width(odds), moneyX = right - 84 - font.width(money);
		if (cw < 300) moneyX = oddsX; // no room for the money column
		else g.drawString(font, money, moneyX, y, Draw.GOOD, false);
		g.drawString(font, odds, oddsX, y, oddsColor, false);
		String name = SolarButton.clip(font, c.name(), moneyX - left - (c.isNew() ? 34 : 8));
		g.drawString(font, name, left, y, c.color(), false);
		if (c.isNew()) g.drawString(font, "NEW", left + font.width(name) + 6, y, Draw.GOLD, false);
	}
}
