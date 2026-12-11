package com.shawarma;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public final class ShawarmaConfig {
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("shawarma.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static ShawarmaMode mode = ShawarmaMode.CLASSIC;

	private ShawarmaConfig() {
	}

	public static void load() {
		try {
			if (!Files.exists(CONFIG_PATH)) {
				save();
				return;
			}

			JsonObject root = JsonParser.parseString(Files.readString(CONFIG_PATH)).getAsJsonObject();
			if (root.has("mode")) {
				mode = ShawarmaMode.byId(root.get("mode").getAsString()).orElse(ShawarmaMode.CLASSIC);
			}
		} catch (Exception exception) {
			ShawarmaMod.LOGGER.warn("Could not read {}, using CLASSIC mode", CONFIG_PATH, exception);
			mode = ShawarmaMode.CLASSIC;
		}
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			JsonObject root = new JsonObject();
			root.addProperty("mode", mode.id());
			Files.writeString(CONFIG_PATH, GSON.toJson(root));
		} catch (Exception exception) {
			ShawarmaMod.LOGGER.warn("Could not save {}", CONFIG_PATH, exception);
		}
	}

	public static ShawarmaMode getMode() {
		return mode;
	}

	public static void setMode(ShawarmaMode newMode) {
		mode = newMode;
		save();
	}
}
