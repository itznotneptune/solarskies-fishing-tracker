// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One catch line from chat. {@code rarity} is null for an Anchor Net, whose line doesn't name its fish. */
record Catch(String name, @Nullable String rarity, int color, long fish, long money, long xp, long odds, boolean isNew, long at) {
	private static final String NUM = "([\\d,.]+[kKmMbBtT]?)";
	/** The Fishing tab's filter from SolarSkies Chat Tabs, with groups around the values. */
	private static final Pattern FISH = Pattern.compile("^\\s*\\+\\s+(.+?)\\s+\\[(?:(\\d+)x\\s+)?([^\\]]+)\\]\\s+\\$" + NUM + "\\s*\\|(.*)$", Pattern.CASE_INSENSITIVE);
	/** Not in that filter, but the server's catch summary counts these fish too. */
	private static final Pattern NET = Pattern.compile("^\\s*\\+\\s+(Anchor Net) landed " + NUM + " fish\\s*\\|\\s*\\$" + NUM + "\\s*\\|(.*)$", Pattern.CASE_INSENSITIVE);
	private static final Pattern XP = Pattern.compile("^[^\\d(]*" + NUM);
	private static final Pattern ODDS = Pattern.compile("\\(1 in " + NUM + "\\)", Pattern.CASE_INSENSITIVE);

	/** Null if the message isn't a catch. */
	static @Nullable Catch parse(Component message, long now) {
		String text = message.getString();
		try {
			Matcher m = FISH.matcher(text);
			if (m.matches()) {
				String tail = m.group(5);
				return new Catch(m.group(1), m.group(3), colorAt(message, m.start(3)), m.group(2) == null ? 1 : Long.parseLong(m.group(2)),
						number(m.group(4)), find(XP, tail), find(ODDS, tail), tail.contains("NEW!"), now);
			}
			m = NET.matcher(text);
			if (m.matches()) return new Catch(m.group(1), null, Draw.TEXT, number(m.group(2)), number(m.group(3)), find(XP, m.group(4)), 0, false, now);
		} catch (NumberFormatException e) {
			FishTracker.LOGGER.warn("Unreadable catch: {}", text);
		}
		return null;
	}

	private static long find(Pattern p, String text) {
		Matcher m = p.matcher(text);
		return m.find() ? number(m.group(1)) : 0;
	}

	/** "1,000", "16k" or "1.2M". */
	static long number(String s) {
		int power = "kmbt".indexOf(Character.toLowerCase(s.charAt(s.length() - 1))) + 1;
		String digits = (power > 0 ? s.substring(0, s.length() - 1) : s).replace(",", "");
		return new BigDecimal(digits).movePointRight(3 * power).setScale(0, RoundingMode.HALF_UP).longValue();
	}

	/** Whole with commas under a million, one decimal and a suffix from there up. */
	static String format(long v) {
		if (v < 1_000_000) return String.format(Locale.ROOT, "%,d", v);
		double d = v / 1e6;
		int i = 0;
		for (; d >= 999.95 && i < 2; i++) d /= 1000;
		return String.format(Locale.ROOT, "%,.1f%c", d, "MBT".charAt(i));
	}

	/** The colour the server gave the character at {@code index}. */
	private static int colorAt(Component message, int index) {
		int[] pos = {0};
		return message.visit((style, part) -> {
			pos[0] += part.length();
			return pos[0] > index ? Optional.of(style.getColor() == null ? Draw.TEXT : 0xFF000000 | style.getColor().getValue()) : Optional.<Integer>empty();
		}, Style.EMPTY).orElse(Draw.TEXT);
	}
}
