package com.shawarma.hardcore;

import com.shawarma.ShawarmaMod;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

public final class ShawarmaHardcore {
	public static final ResourceKey<MobEffect> HARDCORE_MARK_KEY =
		ResourceKey.create(Registries.MOB_EFFECT, ShawarmaMod.id("hardcore_mark"));
	public static final Holder<MobEffect> HARDCORE_MARK =
		Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, HARDCORE_MARK_KEY, new HardcoreMarkEffect());

	private ShawarmaHardcore() {
	}

	/**
	 * Forces class initialization so the hidden marker effect is registered
	 * during mod startup.
	 */
	public static void init() {
	}

	public static void trigger(LivingEntity entity) {
		if (!(entity.level() instanceof ServerLevel level)) {
			return;
		}

		RandomSource random = entity.getRandom();
		HardcoreEvent event = HardcoreEvent.pick(random);

		if (entity instanceof ServerPlayer player) {
			player.addEffect(new MobEffectInstance(HARDCORE_MARK, 20 * 30, 0, false, false, false));
			player.sendOverlayMessage(
				Component.translatable(event.translationKey()).withStyle(ChatFormatting.DARK_RED)
			);
		}

		try {
			run(event, level, entity, random);
		} catch (Exception exception) {
			ShawarmaMod.LOGGER.error("Hardcore event " + event.id() + " failed", exception);
		}
	}

	private static void run(HardcoreEvent event, ServerLevel level, LivingEntity entity, RandomSource random) {
		switch (event) {
			case BIG_EXPLOSION -> level.explode(
				null,
				entity.getX(),
				entity.getY(),
				entity.getZ(),
				24.0F,
				true,
				Level.ExplosionInteraction.TNT
			);
			case LIGHTNING -> lightning(level, entity, random);
			case ENDER_DRAGON -> EntityTypes.ENDER_DRAGON.spawn(
				level,
				BlockPos.containing(entity.getX(), entity.getY() + 10.0, entity.getZ()),
				EntitySpawnReason.COMMAND
			);
			case WITHER -> EntityTypes.WITHER.spawn(
				level,
				BlockPos.containing(entity.getX(), entity.getY() + 5.0, entity.getZ()),
				EntitySpawnReason.COMMAND
			);
			case KILL_ENTITIES -> killEntities(level, entity, 5 * 16);
			case TELEPORT_NETHER -> teleportNether(level, entity);
			case HEALTH_ONE -> entity.setHealth(1.0F);
			case PILLAGERS -> spawnPillagers(level, entity, random);
			case NETHER_INVASION -> netherInvasion(level, entity, random);
			case OBSIDIAN_LAVA_TRAP -> obsidianLavaTrap(level, entity);
		}
	}

	private static void lightning(ServerLevel level, LivingEntity entity, RandomSource random) {
		for (int i = 0; i < 5; i++) {
			double x = entity.getX();
			double z = entity.getZ();
			if (i > 0) {
				x += random.nextInt(-8, 9);
				z += random.nextInt(-8, 9);
			}
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) x, (int) z);
			EntityTypes.LIGHTNING_BOLT.spawn(
				level,
				BlockPos.containing(x, y, z),
				EntitySpawnReason.TRIGGERED
			);
		}
	}

	private static void killEntities(ServerLevel level, LivingEntity eater, int radiusBlocks) {
		killEntitiesInBox(level, eater, eater.getBoundingBox().inflate(radiusBlocks));
	}

	private static void killEntitiesInBox(ServerLevel level, LivingEntity eater, AABB box) {
		for (Entity target : level.getEntities(eater, box)) {
			if (target instanceof LivingEntity living) {
				living.kill(level);
			} else {
				target.discard();
			}
		}
	}

	private static void teleportNether(ServerLevel level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}

		ServerLevel nether = level.getServer().getLevel(Level.NETHER);
		if (nether == null) {
			return;
		}

		int x = player.getBlockX() / 8;
		int z = player.getBlockZ() / 8;
		int y = Mth.clamp(
			nether.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1,
			32,
			120
		);

		CommandSourceStack source = player.createCommandSourceStack()
			.withPermission(PermissionSet.ALL_PERMISSIONS)
			.withSuppressedOutput();
		level.getServer().getCommands().performPrefixedCommand(
			source,
			"execute in minecraft:the_nether run tp @s " + x + " " + y + " " + z
		);
	}

	private static void spawnPillagers(ServerLevel level, LivingEntity entity, RandomSource random) {
		for (int i = 0; i < 100; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = 8.0 + random.nextDouble() * 16.0;
			int x = (int) (entity.getX() + Math.cos(angle) * distance);
			int z = (int) (entity.getZ() + Math.sin(angle) * distance);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

			EntityTypes.PILLAGER.spawn(
				level,
				new BlockPos(x, y, z),
				EntitySpawnReason.EVENT
			);
		}
	}

	private static void obsidianLavaTrap(ServerLevel level, LivingEntity entity) {
		BlockPos feet = entity.blockPosition();

		// Center the victim inside the 1x1 shaft and clear the space for them.
		if (entity instanceof ServerPlayer player) {
			player.teleportTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		} else {
			entity.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		}
		level.setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(feet.above(), Blocks.AIR.defaultBlockState());

		// Floor.
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.setBlockAndUpdate(
					feet.offset(dx, -1, dz),
					Blocks.OBSIDIAN.defaultBlockState()
				);
			}
		}

		// Hollow obsidian column: 1x1 interior, walls one block thick.
		for (int dy = 0; dy <= 2; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (dx == 0 && dz == 0) {
						continue;
					}
					level.setBlockAndUpdate(
						feet.offset(dx, dy, dz),
						Blocks.OBSIDIAN.defaultBlockState()
					);
				}
			}
		}

		// Roof, then a lava source right above the player's head.
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.setBlockAndUpdate(
					feet.offset(dx, 3, dz),
					Blocks.OBSIDIAN.defaultBlockState()
				);
			}
		}
		level.setBlockAndUpdate(feet.above(2), Blocks.LAVA.defaultBlockState());
	}

	private static void netherInvasion(ServerLevel level, LivingEntity entity, RandomSource random) {
		int radius = 32;
		int centerX = entity.getBlockX();
		int centerZ = entity.getBlockZ();

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				int x = centerX + dx;
				int z = centerZ + dz;
				int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
				BlockPos pos = new BlockPos(x, y - 1, z);
				BlockState state = switch (random.nextInt(5)) {
					case 0 -> Blocks.SOUL_SAND.defaultBlockState();
					case 1 -> Blocks.MAGMA_BLOCK.defaultBlockState();
					case 2 -> Blocks.BLACKSTONE.defaultBlockState();
					case 3 -> Blocks.CRIMSON_NYLIUM.defaultBlockState();
					default -> Blocks.NETHERRACK.defaultBlockState();
				};
				level.setBlockAndUpdate(pos, state);

				if (random.nextInt(50) == 0) {
					level.setBlockAndUpdate(pos.above(), Blocks.LAVA.defaultBlockState());
				}
			}
		}

		spawnMobs(level, EntityTypes.GHAST, centerX, centerZ, 2, random, 12);
		spawnMobs(level, EntityTypes.PIGLIN, centerX, centerZ, 5, random, 1);
		spawnMobs(level, EntityTypes.BLAZE, centerX, centerZ, 3, random, 1);
		spawnMobs(level, EntityTypes.ZOMBIFIED_PIGLIN, centerX, centerZ, 5, random, 1);
	}

	private static void spawnMobs(
		ServerLevel level,
		EntityType<?> type,
		double baseX,
		double baseZ,
		int count,
		RandomSource random,
		int yOffset
	) {
		for (int i = 0; i < count; i++) {
			int x = (int) baseX + random.nextInt(-8, 9);
			int z = (int) baseZ + random.nextInt(-8, 9);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + yOffset;

			type.spawn(level, new BlockPos(x, y, z), EntitySpawnReason.EVENT);
		}
	}
}
