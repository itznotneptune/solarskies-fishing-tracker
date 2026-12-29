// SPDX-License-Identifier: LGPL-3.0-only
package dev.solarskies.fishtracker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** config/solarskies-fishing-tracker.json: the all-time totals and the HUD's settings. */
final class Store {
	static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("solarskies-fishing-tracker.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	Stats allTime = new Stats();
	boolean hud = true;
	/** HUD position, as a share of the free space on screen. */
	double hudX = 0.99, hudY = 0.02;

	static Store load() {
		if (!Files.exists(FILE)) return new Store();
		try {
			Store s = GSON.fromJson(Files.readString(FILE), Store.class);
			if (s != null && s.allTime != null && s.allTime.rarities != null) return s;
		} catch (IOException | JsonParseException e) {
			FishTracker.LOGGER.error("Can't read {}", FILE, e);
		}
		try { // never overwrite totals that couldn't be read
			Files.move(FILE, FILE.resolveSibling(FILE.getFileName() + ".broken-" + System.currentTimeMillis()));
		} catch (IOException e) {
			FishTracker.LOGGER.error("Can't set {} aside", FILE, e);
		}
		return new Store();
	}

	void save() {
		Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
		try {
			Files.writeString(tmp, GSON.toJson(this));
			Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			FishTracker.LOGGER.error("Can't save {}", FILE, e);
		}
	}
}
