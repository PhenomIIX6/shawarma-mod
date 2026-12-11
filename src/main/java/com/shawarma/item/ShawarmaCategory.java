package com.shawarma.item;

import net.minecraft.ChatFormatting;

public enum ShawarmaCategory {
	POSITIVE("tooltip.shawarma.positive", ChatFormatting.GREEN),
	NEGATIVE("tooltip.shawarma.negative", ChatFormatting.RED),
	RANDOM("tooltip.shawarma.random", ChatFormatting.GOLD);

	private final String tooltipKey;
	private final ChatFormatting color;

	ShawarmaCategory(String tooltipKey, ChatFormatting color) {
		this.tooltipKey = tooltipKey;
		this.color = color;
	}

	public String tooltipKey() {
		return tooltipKey;
	}

	public ChatFormatting color() {
		return color;
	}
}
