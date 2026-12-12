package com.shawarma.network;

import com.shawarma.ShawarmaMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SnakeResultPayload(boolean win) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SnakeResultPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(ShawarmaMod.MOD_ID, "snake_result"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SnakeResultPayload> CODEC = StreamCodec.of(
		(buffer, payload) -> buffer.writeBoolean(payload.win()),
		buffer -> new SnakeResultPayload(buffer.readBoolean())
	);

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
