package com.shawarma.hardcore;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Invisible marker effect. It is only used client-side to decide whether the
 * custom "you died from shawarma" screen should be shown.
 */
public class HardcoreMarkEffect extends MobEffect {
	public HardcoreMarkEffect() {
		super(MobEffectCategory.NEUTRAL, 0xAA0000);
	}
}
