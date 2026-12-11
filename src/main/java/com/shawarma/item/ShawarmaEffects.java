package com.shawarma.item;

import com.shawarma.ShawarmaMode;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public final class ShawarmaEffects {
	private static final int MIN_DURATION_TICKS = 20 * 60;
	private static final int MAX_DURATION_TICKS = 20 * 60 * 5;
	private static final int CLASSIC_MAX_AMPLIFIER = 254;
	private static final int LITE_MAX_AMPLIFIER = 9;

	// Instant effects use "6 << amplifier" / "4 << amplifier" internally.
	// Capping them at 28 avoids integer overflow while still being instantly lethal/healing.
	private static final int MAX_INSTANT_AMPLIFIER = 28;
	private static final int LITE_MAX_INSTANT_AMPLIFIER = 9;
	private static final int LITE_MAX_HARMFUL_INSTANT_AMPLIFIER = 0;

	private static final List<Holder<MobEffect>> POSITIVE = List.of(
		MobEffects.SPEED,
		MobEffects.HASTE,
		MobEffects.STRENGTH,
		MobEffects.INSTANT_HEALTH,
		MobEffects.JUMP_BOOST,
		MobEffects.REGENERATION,
		MobEffects.RESISTANCE,
		MobEffects.FIRE_RESISTANCE,
		MobEffects.WATER_BREATHING,
		MobEffects.INVISIBILITY,
		MobEffects.NIGHT_VISION,
		MobEffects.HEALTH_BOOST,
		MobEffects.ABSORPTION,
		MobEffects.SATURATION,
		MobEffects.LUCK,
		MobEffects.SLOW_FALLING,
		MobEffects.CONDUIT_POWER,
		MobEffects.DOLPHINS_GRACE,
		MobEffects.HERO_OF_THE_VILLAGE,
		MobEffects.BREATH_OF_THE_NAUTILUS
	);

	private static final List<Holder<MobEffect>> NEGATIVE = List.of(
		MobEffects.SLOWNESS,
		MobEffects.MINING_FATIGUE,
		MobEffects.INSTANT_DAMAGE,
		MobEffects.NAUSEA,
		MobEffects.BLINDNESS,
		MobEffects.HUNGER,
		MobEffects.WEAKNESS,
		MobEffects.POISON,
		MobEffects.WITHER,
		MobEffects.LEVITATION,
		MobEffects.UNLUCK,
		MobEffects.BAD_OMEN,
		MobEffects.DARKNESS,
		MobEffects.TRIAL_OMEN,
		MobEffects.RAID_OMEN,
		MobEffects.WIND_CHARGED,
		MobEffects.WEAVING,
		MobEffects.OOZING,
		MobEffects.INFESTED
	);

	private ShawarmaEffects() {
	}

	public static void applyRandom(LivingEntity entity, ShawarmaCategory category, ShawarmaMode mode) {
		RandomSource random = entity.getRandom();
		boolean positive = switch (category) {
			case POSITIVE -> true;
			case NEGATIVE -> false;
			case RANDOM -> random.nextBoolean();
		};

		List<Holder<MobEffect>> pool = positive ? POSITIVE : NEGATIVE;
		Holder<MobEffect> effect = pool.get(random.nextInt(pool.size()));
		boolean instant = effect.value().isInstantaneous();

		int maxAmplifier = mode == ShawarmaMode.LITE ? LITE_MAX_AMPLIFIER : CLASSIC_MAX_AMPLIFIER;
		int amplifier = random.nextInt(0, maxAmplifier + 1);
		int duration;

		if (instant) {
			int instantMax = mode == ShawarmaMode.LITE
				? (positive ? LITE_MAX_INSTANT_AMPLIFIER : LITE_MAX_HARMFUL_INSTANT_AMPLIFIER)
				: MAX_INSTANT_AMPLIFIER;
			amplifier = Math.min(amplifier, instantMax);
			duration = 1;
		} else {
			duration = random.nextInt(MIN_DURATION_TICKS, MAX_DURATION_TICKS + 1);
		}

		entity.addEffect(new MobEffectInstance(effect, duration, amplifier));
	}
}
