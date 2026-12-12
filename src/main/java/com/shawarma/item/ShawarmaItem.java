package com.shawarma.item;

import com.shawarma.ShawarmaConfig;
import com.shawarma.ShawarmaMode;
import com.shawarma.hardcore.ShawarmaHardcore;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ShawarmaItem extends Item {
	private final ShawarmaCategory category;

	public ShawarmaItem(Properties properties, ShawarmaCategory category) {
		super(properties);
		this.category = category;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		ItemStack result = super.finishUsingItem(stack, level, entity);

		if (!level.isClientSide()) {
			ShawarmaMode mode = ShawarmaConfig.getMode();
			ShawarmaEffects.applyRandom(entity, category, mode);

			if (this == ShawarmaItems.GEKOVI
				&& entity.getRandom().nextFloat() < 0.15F
				&& level instanceof ServerLevel serverLevel) {
				sprayWhiteSauce(serverLevel, entity);
			}

			if (mode == ShawarmaMode.HARDCORE) {
				ShawarmaHardcore.trigger(entity);
			}
		}

		return result;
	}

	public ShawarmaCategory category() {
		return category;
	}

	private static void sprayWhiteSauce(ServerLevel level, LivingEntity entity) {
		level.sendParticles(
			ParticleTypes.SNOWFLAKE,
			entity.getX(),
			entity.getY() + 1.2,
			entity.getZ(),
			45,
			1.0,
			0.8,
			1.0,
			0.2
		);

		for (int i = 0; i < 20; i++) {
			double angle = Math.PI * 2.0 * i / 20.0;
			Snowball snowball = EntityTypes.SNOWBALL.spawn(
				level,
				entity.blockPosition().above(),
				EntitySpawnReason.TRIGGERED
			);
			if (snowball == null) {
				continue;
			}

			snowball.setPos(
				entity.getX() + Math.cos(angle) * 0.8,
				entity.getY() + 1.2,
				entity.getZ() + Math.sin(angle) * 0.8
			);
			snowball.shoot(Math.cos(angle), 0.15, Math.sin(angle), 1.4F, 0.4F);
		}
	}
}
