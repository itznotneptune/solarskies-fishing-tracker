// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/** Totals over a set of catches. Saved as JSON for the all-time totals. */
final class Stats {
	static final class Rarity {
		long fish;
		int color;
	}

	long fish, money, xp, newFinds;
	/** Time spent fishing: gaps between catches, without breaks. */
	long activeMs;
	Map<String, Rarity> rarities = new LinkedHashMap<>();
	@Nullable Catch best;

	void add(Catch c, long gapMs) {
		fish += c.fish();
		money += c.money();
		xp += c.xp();
		activeMs += gapMs;
		if (c.isNew()) newFinds++;
		if (c.rarity() != null) {
			Rarity r = rarities.computeIfAbsent(c.rarity(), k -> new Rarity());
			r.fish += c.fish();
			r.color = c.color();
		}
		if (c.odds() > 0 && (best == null || c.odds() > best.odds())) best = c;
	}

	/** {@code total} per hour of fishing; "-" until there's a minute to go by. */
	String perHour(long total) {
		return activeMs < 60_000 ? "-" : Catch.format(Math.round(total * 3_600_000d / activeMs));
	}

	String time() {
		long min = activeMs / 60_000;
		return min < 60 ? min + "m" : min / 60 + "h " + min % 60 + "m";
	}
}
