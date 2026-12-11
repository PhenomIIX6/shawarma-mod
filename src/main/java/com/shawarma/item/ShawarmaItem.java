package com.shawarma.item;

import com.shawarma.ShawarmaConfig;
import com.shawarma.ShawarmaMode;
import com.shawarma.hardcore.ShawarmaHardcore;
import net.minecraft.world.entity.LivingEntity;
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

			if (mode == ShawarmaMode.HARDCORE) {
				ShawarmaHardcore.trigger(entity);
			}
		}

		return result;
	}

	public ShawarmaCategory category() {
		return category;
	}
}
