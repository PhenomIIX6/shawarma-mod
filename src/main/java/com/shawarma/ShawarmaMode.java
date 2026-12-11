package com.shawarma;

import java.util.Optional;

public enum ShawarmaMode {
	LITE("lite", "mode.shawarma.lite"),
	CLASSIC("classic", "mode.shawarma.classic"),
	HARDCORE("hardcore", "mode.shawarma.hardcore");

	private final String id;
	private final String translationKey;

	ShawarmaMode(String id, String translationKey) {
		this.id = id;
		this.translationKey = translationKey;
	}

	public String id() {
		return id;
	}

	public String translationKey() {
		return translationKey;
	}

	public static Optional<ShawarmaMode> byId(String id) {
		for (ShawarmaMode mode : values()) {
			if (mode.id.equalsIgnoreCase(id)) {
				return Optional.of(mode);
			}
		}
		return Optional.empty();
	}
}
