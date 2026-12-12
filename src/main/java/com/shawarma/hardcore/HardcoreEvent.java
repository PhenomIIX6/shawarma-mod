package com.shawarma.hardcore;

import net.minecraft.util.RandomSource;

public enum HardcoreEvent {
	BIG_EXPLOSION("big_explosion", 10),
	LIGHTNING("lightning", 10),
	ENDER_DRAGON("ender_dragon", 6),
	WITHER("wither", 6),
	KILL_ENTITIES("kill_entities", 8),
	TELEPORT_NETHER("teleport_nether", 8),
	HEALTH_ONE("health_one", 10),
	PILLAGERS("pillagers", 8),
	NETHER_INVASION("nether_invasion", 8),
	OBSIDIAN_LAVA_TRAP("obsidian_lava_trap", 8),
	COBWEB_SPIDERS("cobweb_spiders", 8),
	ZOMBIE_GIANTS("zombie_giants", 6),
	TNT_COBWEB("tnt_cobweb", 8),
	CREDIT_SCAM("credit_scam", 6),
	ANGRY_WOLVES("angry_wolves", 4),
	BEES("bees", 8),
	CREEPERS("creepers", 8),
	END_TELEPORT("end_teleport", 6),
	BEDROCK_SNAKE("bedrock_snake", 4),
	PRISON_VITALYA("prison_vitalya", 6),
	SKY_PARKOUR("sky_parkour", 6);

	private final String id;
	private final int weight;

	HardcoreEvent(String id, int weight) {
		this.id = id;
		this.weight = weight;
	}

	public String id() {
		return id;
	}

	public String translationKey() {
		return "hardcore.shawarma." + id;
	}

	public static HardcoreEvent pick(RandomSource random) {
		int totalWeight = 0;
		for (HardcoreEvent event : values()) {
			totalWeight += event.weight;
		}

		int roll = random.nextInt(totalWeight);
		for (HardcoreEvent event : values()) {
			roll -= event.weight;
			if (roll < 0) {
				return event;
			}
		}

		return BIG_EXPLOSION;
	}
}
