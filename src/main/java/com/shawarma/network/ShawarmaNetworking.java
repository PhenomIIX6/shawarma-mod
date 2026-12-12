package com.shawarma.network;

import com.shawarma.hardcore.ShawarmaHardcore;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class ShawarmaNetworking {
	private ShawarmaNetworking() {
	}

	public static void registerCommon() {
		PayloadTypeRegistry.clientboundPlay().register(SnakeStartPayload.TYPE, SnakeStartPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SnakeResultPayload.TYPE, SnakeResultPayload.CODEC);

		ServerPlayNetworking.registerGlobalReceiver(SnakeResultPayload.TYPE, (payload, context) -> {
			context.server().execute(() -> {
				ShawarmaHardcore.handleSnakeResult(context.player(), payload.win());
			});
		});
	}
}
