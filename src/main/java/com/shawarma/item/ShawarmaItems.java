package com.shawarma.item;

import com.shawarma.ShawarmaMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ShawarmaItems {
	private static final FoodProperties SHAWARMA_FOOD = new FoodProperties.Builder()
		.nutrition(8)
		.saturationModifier(0.8F)
		.alwaysEdible()
		.build();

	private static final List<Item> MUTABLE_ALL = new ArrayList<>();
	public static final List<Item> ALL = Collections.unmodifiableList(MUTABLE_ALL);

	public static final Item GEKOVI = register("gekovi", ShawarmaCategory.POSITIVE);
	public static final Item KAMSHOT = register("kamshot", ShawarmaCategory.NEGATIVE);
	public static final Item VOKZAL = register("vokzal", ShawarmaCategory.NEGATIVE);
	public static final Item KEBABNIK = register("kebabnik", ShawarmaCategory.RANDOM);
	public static final Item PANCHO_GRILL = register("pancho_grill", ShawarmaCategory.RANDOM);
	public static final Item HALAL = register("halal", ShawarmaCategory.POSITIVE);
	public static final Item VEGAN = register("vegan", ShawarmaCategory.RANDOM);
	public static final Item PANCHO_GNIL = register("pancho_gnil", ShawarmaCategory.NEGATIVE);

	public static final ResourceKey<CreativeModeTab> CREATIVE_TAB_KEY =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, ShawarmaMod.id("shawarma"));

	private static final ResourceKey<CreativeModeTab> VANILLA_FOOD_TAB =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("food_and_drinks"));

	private ShawarmaItems() {
	}

	public static void registerCreativeTab() {
		CreativeModeTab tab = FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.shawarma"))
			.icon(() -> new ItemStack(GEKOVI))
			.displayItems((parameters, output) -> ALL.forEach(output::accept))
			.build();

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CREATIVE_TAB_KEY, tab);
		CreativeModeTabEvents.modifyOutputEvent(VANILLA_FOOD_TAB)
			.register(output -> ALL.forEach(output::accept));
	}

	private static Item register(String name, ShawarmaCategory category) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ShawarmaMod.id(name));
		Component tooltip = Component.translatable(category.tooltipKey()).withStyle(category.color());
		Item item = new ShawarmaItem(
			new Item.Properties()
				.setId(key)
				.food(SHAWARMA_FOOD)
				.component(DataComponents.LORE, new ItemLore(List.of(tooltip), List.of(tooltip))),
			category
		);

		Registry.register(BuiltInRegistries.ITEM, key, item);
		MUTABLE_ALL.add(item);
		return item;
	}
}
