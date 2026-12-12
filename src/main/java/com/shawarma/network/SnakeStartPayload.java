package com.shawarma.network;

import com.shawarma.ShawarmaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SnakeStartPayload(int timeoutTicks) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SnakeStartPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShawarmaMod.MOD_ID, "snake_start"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SnakeStartPayload> CODEC = StreamCodec.of(
		(buffer, payload) -> buffer.writeVarInt(payload.timeoutTicks()),
		buffer -> new SnakeStartPayload(buffer.readVarInt())
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
