// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.Deque;

public final class FishTracker implements ClientModInitializer {
	static final String MOD_ID = "solarfishtracker";
	static final Logger LOGGER = LoggerFactory.getLogger("SolarSkies Fishing Tracker");
	/** A longer gap between catches is a break, not fishing time. */
	private static final long BREAK_MS = 120_000;
	private static final int RECENT = 50, SAVE_TICKS = 1200;

	static Store store;
	static Stats session = new Stats();
	/** This session's latest catches, newest first. */
	static final Deque<Catch> recent = new ArrayDeque<>();
	public static KeyMapping openKey;
	private static long lastCatch;
	private static boolean unsaved;
	private static int ticks;

	@Override
	public void onInitializeClient() {
		store = Store.load();
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.solarfishtracker.open", InputConstants.Type.KEYSYM, InputConstants.KEY_F8,
				KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"))));
		// Before the chat is drawn, so it also sees messages that Chat Tabs keeps out of the main chat.
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) onMessage(message, System.currentTimeMillis()); });
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(MOD_ID, "hud"), (g, delta) -> Hud.draw(g));
		ClientTickEvents.END_CLIENT_TICK.register(FishTracker::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> store.save());
	}

	static void onMessage(Component message, long now) {
		Catch c = Catch.parse(message, now);
		if (c == null) return;
		long gap = now - lastCatch;
		if (gap < 0 || gap > BREAK_MS) gap = 0;
		lastCatch = now;
		session.add(c, gap);
		store.allTime.add(c, gap);
		recent.addFirst(c);
		if (recent.size() > RECENT) recent.removeLast();
		unsaved = true;
	}

	static void resetSession() {
		session = new Stats();
		recent.clear();
	}

	private static void tick(Minecraft mc) {
		while (openKey.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new TrackerScreen(false));
		if (unsaved && ++ticks >= SAVE_TICKS) {
			ticks = 0;
			unsaved = false;
			store.save();
		}
	}
}
