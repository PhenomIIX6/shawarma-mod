package com.shawarma;

import com.shawarma.command.ShawarmaCommand;
import com.shawarma.hardcore.ShawarmaHardcore;
import com.shawarma.item.ShawarmaItems;
import com.shawarma.network.ShawarmaNetworking;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ShawarmaMod implements ModInitializer {
	public static final String MOD_ID = "shawarma";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ShawarmaConfig.load();
		ShawarmaHardcore.init();
		ShawarmaNetworking.registerCommon();
		ShawarmaItems.registerCreativeTab();
		ShawarmaCommand.register();

		LOGGER.info("Loaded {} shawarma items, mode = {}", ShawarmaItems.ALL.size(), ShawarmaConfig.getMode().id());
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
