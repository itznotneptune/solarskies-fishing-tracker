// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.network.chat.Component;

import java.util.Objects;

/** Real SolarSkies lines sent by a real server, then the HUD, the window and the saved file. */
public final class TrackerTest implements FabricClientGameTest {
	private static void eq(Object want, Object got, String what) {
		if (!Objects.equals(want, got)) throw new AssertionError(what + ": expected " + want + ", got " + got);
	}

	private static void line(TestSingleplayerContext sp, String name, String rarity, String color, String tail) {
		sp.getServer().runCommand("tellraw @a [\"\",{\"text\":\" + " + name + " \"},{\"text\":\"[" + rarity + "]\",\"color\":\"" + color + "\"},{\"text\":\" " + tail + "\"}]");
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		eq(16_000L, Catch.number("16k"), "16k");
		eq(1_234_500L, Catch.number("1,234.5K"), "1,234.5K");
		eq("999,999", Catch.format(999_999), "under a million");
		eq("1.2M", Catch.format(1_234_567), "millions");
		eq("1.0B", Catch.format(999_990_000), "rounds up to the next suffix");

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			ctx.runOnClient(c -> { FishTracker.store = new Store(); FishTracker.resetSession(); });
			line(sp, "Pathetic Bass", "Common", "gray", "$16k | 🧪3.4k (1 in 40)");
			line(sp, "Pathetic Bass", "Common", "gray", "$16k | 🧪3.4k (1 in 40)"); // a double catch: both count
			line(sp, "Titanic Crab", "Rare", "aqua", "$60k | 🧪23.8k (1 in 1,000)");
			line(sp, "Pathetic Megalodon", "Epic", "light_purple", "$100k | 🧪10.2k (1 in 3,000) NEW!");
			sp.getServer().runCommand("tellraw @a \" + Anchor Net landed 15 fish | $360k | 🧪160.1k\"");
			// Not catches: a player quoting one, a proc, another player being monitored.
			sp.getServer().runCommand("tellraw @a \"[217] SomePlayer ➡  + Titanic Crab [Rare] $60k | 🧪23.8k (1 in 1,000)\"");
			sp.getServer().runCommand("tellraw @a \" + 1x Common Fish (Treasure Bite)\"");
			sp.getServer().runCommand("tellraw @a \"[MONITORING] OtherPlayer caught Solid Cod (10k total)\"");
			ctx.waitTicks(20);
			ctx.runOnClient(c -> {
				for (Stats s : new Stats[] {FishTracker.session, FishTracker.store.allTime}) {
					eq(19L, s.fish, "fish");
					eq(552_000L, s.money, "money");
					eq(200_900L, s.xp, "xp");
					eq(1L, s.newFinds, "new finds");
					eq(2L, s.rarities.get("Common").fish, "commons");
					eq(0xFF55FFFF, s.rarities.get("Rare").color, "colour from chat");
					eq("Pathetic Megalodon", s.best.name(), "rarest");
				}
				FishTracker.store.save();
				eq(552_000L, Store.load().allTime.money, "money after reload");
				eq("Pathetic Megalodon", Store.load().allTime.best.name(), "rarest after reload");

				// Catches 10 s apart count as fishing time; a 10-minute break doesn't.
				FishTracker.resetSession();
				long t = System.currentTimeMillis() + 3_600_000;
				String[] fish = {"Scrawny Trout [Common] $16k | 🧪13.6k (1 in 50)", "Frail Oarfish [Epic] $100k | 🧪17k (1 in 5,000)", "Pathetic Moray Eel [Rare] $60k | 🧪13.6k (1 in 900)", "Cursed Minnow [Epic] $100k | 🧪13.6k (1 in 3,200) NEW!"};
				for (int i = 0; i < 37; i++) FishTracker.onMessage(Component.literal(" + " + fish[i % 7 == 6 ? 1 + i % 3 : 0]), t + i * 10_000L);
				FishTracker.onMessage(Component.literal(" + Anchor Net landed 15 fish | $360k | 🧪160.1k"), t + 960_000);
				eq(360_000L, FishTracker.session.activeMs, "fishing time");
				eq("520", FishTracker.session.perHour(FishTracker.session.fish), "fish per hour");
				for (Catch x : FishTracker.recent.toArray(new Catch[0])) if (x.rarity() != null) eq(Draw.TEXT, x.color(), "no colour");
				FishTracker.session.rarities.get("Common").color = 0xFFAAAAAA;
				FishTracker.session.rarities.get("Rare").color = 0xFF55FFFF;
				FishTracker.session.rarities.get("Epic").color = 0xFFFF55FF;
			});
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.waitTicks(5);
			ctx.takeScreenshot("hud");
			ctx.getInput().pressKey(FishTracker.openKey);
			ctx.waitForScreen(TrackerScreen.class);
			ctx.waitTicks(3);
			ctx.takeScreenshot("session");

			ctx.getInput().scroll(-12);
			ctx.waitTicks(3);
			ctx.takeScreenshot("recent");

			// Move mode: drag the HUD panel left; Esc goes back to the window, not to the game.
			ctx.clickScreenButton("Move panel");
			ctx.waitTicks(3);
			double scale = ctx.computeOnClient(c -> (double) c.getWindow().getGuiScale());
			double before = FishTracker.store.hudX;
			ctx.getInput().setCursorPos((Hud.x + 8) * scale, (Hud.y + 8) * scale);
			ctx.getInput().holdMouse(0);
			ctx.waitTick();
			ctx.getInput().setCursorPos((Hud.x + 8 - 200) * scale, (Hud.y + 8) * scale);
			ctx.waitTick();
			ctx.getInput().releaseMouse(0);
			ctx.waitTick();
			if (FishTracker.store.hudX >= before - 0.1) throw new AssertionError("HUD didn't move: " + before + " -> " + FishTracker.store.hudX);
			ctx.takeScreenshot("moving");
			ctx.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
			ctx.waitTicks(2);
			ctx.waitForScreen(TrackerScreen.class);

			ctx.runOnClient(c -> c.gui.setScreen(new TrackerScreen(true)));
			ctx.waitTicks(3);
			ctx.takeScreenshot("all-time");
			ctx.getInput().resizeWindow(854, 480);
			ctx.waitTicks(5);
			ctx.takeScreenshot("small-window");
			ctx.setScreen(() -> null);
		}
	}
}
