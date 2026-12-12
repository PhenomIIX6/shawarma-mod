package com.shawarma.client;

import com.shawarma.client.screen.SnakeScreen;
import com.shawarma.hardcore.ShawarmaHardcore;
import com.shawarma.network.SnakeStartPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class ShawarmaClient implements ClientModInitializer {
	private static final Set<Screen> DECORATED_DEATH_SCREENS =
		Collections.newSetFromMap(new WeakHashMap<>());

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(SnakeStartPayload.TYPE, (payload, context) -> {
			context.client().execute(() -> {
				context.client().setScreenAndShow(new SnakeScreen(payload.timeoutTicks()));
			});
		});

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof DeathScreen) || !DECORATED_DEATH_SCREENS.add(screen)) {
				return;
			}

			ScreenEvents.afterForeground(screen).register((currentScreen, graphics, mouseX, mouseY, tickDelta) -> {
				if (client.player == null || !client.player.hasEffect(ShawarmaHardcore.HARDCORE_MARK)) {
					return;
				}

				int width = graphics.guiWidth();
				int height = graphics.guiHeight();
				int top = Math.max(10, height / 8);
				int bottom = Math.max(top + 100, height - 60);

				graphics.fill(0, top, width, bottom, 0xD8150505);
				graphics.centeredText(
					client.font,
					Component.translatable("death.shawarma.title"),
					width / 2,
					top + 24,
					0xFFFF5555
				);
				graphics.centeredText(
					client.font,
					Component.translatable("death.shawarma.message"),
					width / 2,
					top + 58,
					0xFFFFFFFF
				);
				graphics.centeredText(
					client.font,
					Component.translatable("death.shawarma.card"),
					width / 2,
					top + 78,
					0xFFFFD700
				);
				graphics.centeredText(
					client.font,
					Component.translatable("death.shawarma.footer"),
					width / 2,
					top + 104,
					0xFFAAAAAA
				);
			});
		});
	}
}
