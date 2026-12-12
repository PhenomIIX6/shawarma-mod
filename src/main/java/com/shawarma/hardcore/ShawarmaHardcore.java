package com.shawarma.hardcore;

import com.shawarma.ShawarmaMod;
import com.shawarma.network.SnakeStartPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ShawarmaHardcore {
	public static final ResourceKey<MobEffect> HARDCORE_MARK_KEY =
		ResourceKey.create(Registries.MOB_EFFECT, ShawarmaMod.id("hardcore_mark"));
	public static final Holder<MobEffect> HARDCORE_MARK =
		Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, HARDCORE_MARK_KEY, new HardcoreMarkEffect());

	private static final Deque<Runnable> DELAYED_TASKS = new ArrayDeque<>();
	private static final int DELAYED_TASKS_PER_TICK = 8;
	private static final int SNAKE_TIMEOUT_TICKS = 20 * 60;
	private static final Map<UUID, SnakeSession> SNAKE_SESSIONS = new HashMap<>();

	private ShawarmaHardcore() {
	}

	/**
	 * Forces class initialization so the hidden marker effect is registered
	 * during mod startup, and starts the small delayed-spawn queue.
	 */
	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (int i = 0; i < DELAYED_TASKS_PER_TICK; i++) {
				Runnable task = DELAYED_TASKS.poll();
				if (task == null) {
					break;
				}
				try {
					task.run();
				} catch (Exception exception) {
					ShawarmaMod.LOGGER.error("Delayed shawarma spawn failed", exception);
				}
			}

			tickSnakeSessions(server);
		});

		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			DELAYED_TASKS.clear();
			SNAKE_SESSIONS.clear();
		});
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
			case COBWEB_SPIDERS -> cobwebSpiders(level, entity, random);
			case ZOMBIE_GIANTS -> zombieGiants(level, entity, random);
			case TNT_COBWEB -> tntCobweb(level, entity, random);
			case CREDIT_SCAM -> creditScam(level, entity);
			case ANGRY_WOLVES -> angryWolves(level, entity, random);
			case BEES -> bees(level, entity, random);
			case CREEPERS -> creepers(level, entity, random);
			case END_TELEPORT -> endTeleport(level, entity);
			case BEDROCK_SNAKE -> startSnake(level, entity);
			case PRISON_VITALYA -> prisonVitalya(level, entity);
			case SKY_PARKOUR -> skyParkour(level, entity);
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

	private static void cobwebSpiders(ServerLevel level, LivingEntity entity, RandomSource random) {
		placeCobwebs(level, entity);

		for (int i = 0; i < 40; i++) {
			DELAYED_TASKS.add(() -> spawnCaveSpider(level, entity, random));
		}
	}

	private static void spawnCaveSpider(ServerLevel level, LivingEntity entity, RandomSource random) {
		double angle = random.nextDouble() * Math.PI * 2.0;
		double distance = 2.0 + random.nextDouble() * 4.0;
		int x = (int) (entity.getX() + Math.cos(angle) * distance);
		int z = (int) (entity.getZ() + Math.sin(angle) * distance);
		int y = entity.getBlockY() + random.nextInt(-1, 2);

		EntityTypes.CAVE_SPIDER.spawn(level, new BlockPos(x, y, z), EntitySpawnReason.EVENT);
	}

	private static void placeCobwebs(ServerLevel level, LivingEntity entity) {
		BlockPos feet = entity.blockPosition();

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				level.setBlockAndUpdate(feet.offset(dx, 0, dz), Blocks.COBWEB.defaultBlockState());
				level.setBlockAndUpdate(feet.offset(dx, 1, dz), Blocks.COBWEB.defaultBlockState());
			}
		}
	}

	private static void tntCobweb(ServerLevel level, LivingEntity entity, RandomSource random) {
		placeCobwebs(level, entity);

		for (int i = 0; i < 8; i++) {
			double angle = Math.PI * 2.0 * i / 8.0;
			double x = entity.getX() + Math.cos(angle) * 2.5;
			double z = entity.getZ() + Math.sin(angle) * 2.5;
			PrimedTnt tnt = EntityTypes.TNT.spawn(
				level,
				BlockPos.containing(x, entity.getY() + 1.0, z),
				EntitySpawnReason.TRIGGERED
			);
			if (tnt != null) {
				tnt.setFuse(50);
			}
		}
	}

	private static void zombieGiants(ServerLevel level, LivingEntity entity, RandomSource random) {
		for (int i = 0; i < 10; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = 8.0 + random.nextDouble() * 8.0;
			int x = (int) (entity.getX() + Math.cos(angle) * distance);
			int z = (int) (entity.getZ() + Math.sin(angle) * distance);
			int y = entity.getBlockY() + 10;

			Zombie zombie = EntityTypes.ZOMBIE.spawn(
				level,
				new BlockPos(x, y, z),
				EntitySpawnReason.EVENT
			);
			if (zombie != null) {
				AttributeInstance scale = zombie.getAttribute(Attributes.SCALE);
				if (scale != null) {
					scale.setBaseValue(5.0);
				}
				zombie.setTarget(entity);
			}
		}
	}

	private static void creditScam(ServerLevel level, LivingEntity entity) {
		if (entity instanceof ServerPlayer player) {
			player.getInventory().clearContent();
			player.sendSystemMessage(
				Component.translatable("hardcore.shawarma.credit_scam.message").withStyle(ChatFormatting.RED)
			);
		}
	}

	private static void angryWolves(ServerLevel level, LivingEntity entity, RandomSource random) {
		for (int i = 0; i < 228; i++) {
			DELAYED_TASKS.add(() -> spawnAngryWolf(level, entity, random));
		}
	}

	private static void spawnAngryWolf(ServerLevel level, LivingEntity entity, RandomSource random) {
		BlockPos pos = findSpawnPos(level, entity, random, 6.0, 20.0, 0);
		Wolf wolf = EntityTypes.WOLF.spawn(level, pos, EntitySpawnReason.EVENT);
		if (wolf != null) {
			wolf.setTarget(entity);
			wolf.setPersistentAngerTarget(EntityReference.of(entity));
			wolf.startPersistentAngerTimer();
			wolf.setAggressive(true);
		}
	}

	private static void bees(ServerLevel level, LivingEntity entity, RandomSource random) {
		for (int i = 0; i < 69; i++) {
			DELAYED_TASKS.add(() -> spawnAngryBee(level, entity, random));
		}
	}

	private static void spawnAngryBee(ServerLevel level, LivingEntity entity, RandomSource random) {
		BlockPos pos = findSpawnPos(level, entity, random, 4.0, 12.0, 2);
		Bee bee = EntityTypes.BEE.spawn(level, pos, EntitySpawnReason.EVENT);
		if (bee != null) {
			bee.setTarget(entity);
			bee.setPersistentAngerTarget(EntityReference.of(entity));
			bee.startPersistentAngerTimer();
			bee.setAggressive(true);
		}
	}

	private static BlockPos findSpawnPos(
		ServerLevel level,
		LivingEntity entity,
		RandomSource random,
		double minDistance,
		double maxDistance,
		int yOffset
	) {
		for (int attempt = 0; attempt < 10; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			double distance = minDistance + random.nextDouble() * (maxDistance - minDistance);
			int x = (int) (entity.getX() + Math.cos(angle) * distance);
			int z = (int) (entity.getZ() + Math.sin(angle) * distance);
			int y = entity.getBlockY() + yOffset;
			BlockPos pos = new BlockPos(x, y, z);

			if (level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()) {
				return pos;
			}
		}

		return entity.blockPosition().above();
	}

	private static void creepers(ServerLevel level, LivingEntity entity, RandomSource random) {
		for (int i = 0; i < 67; i++) {
			DELAYED_TASKS.add(() -> spawnCreeper(level, entity, random));
		}
	}

	private static void spawnCreeper(ServerLevel level, LivingEntity entity, RandomSource random) {
		BlockPos pos = findSpawnPos(level, entity, random, 6.0, 20.0, 0);
		Creeper creeper = EntityTypes.CREEPER.spawn(level, pos, EntitySpawnReason.EVENT);
		if (creeper != null) {
			creeper.setTarget(entity);
		}
	}

	private static void endTeleport(ServerLevel level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}

		ServerLevel end = level.getServer().getLevel(Level.END);
		if (end == null) {
			return;
		}

		CommandSourceStack source = player.createCommandSourceStack()
			.withPermission(PermissionSet.ALL_PERMISSIONS)
			.withSuppressedOutput();
		level.getServer().getCommands().performPrefixedCommand(
			source,
			"execute in minecraft:the_end run tp @s 10 70 0"
		);
	}

	private static void startSnake(ServerLevel level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}

		SnakeSession previous = SNAKE_SESSIONS.remove(player.getUUID());
		if (previous != null) {
			clearSnakeCage(previous.level, previous.center);
		}

		BlockPos center = player.blockPosition();
		buildSnakeCage(level, center);
		player.teleportTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
		SNAKE_SESSIONS.put(
			player.getUUID(),
			new SnakeSession(level, center, level.getServer().getTickCount() + SNAKE_TIMEOUT_TICKS)
		);
		ServerPlayNetworking.send(player, new SnakeStartPayload(SNAKE_TIMEOUT_TICKS));
	}

	private static void buildSnakeCage(ServerLevel level, BlockPos center) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				for (int y = -1; y <= 3; y++) {
					boolean interior = Math.abs(x) <= 1 && Math.abs(z) <= 1 && y >= 0 && y <= 2;
					level.setBlockAndUpdate(
						center.offset(x, y, z),
						interior ? Blocks.AIR.defaultBlockState() : Blocks.BEDROCK.defaultBlockState()
					);
				}
			}
		}
	}

	private static void clearSnakeCage(ServerLevel level, BlockPos center) {
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				for (int y = -1; y <= 3; y++) {
					boolean interior = Math.abs(x) <= 1 && Math.abs(z) <= 1 && y >= 0 && y <= 2;
					if (!interior) {
						level.setBlockAndUpdate(center.offset(x, y, z), Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
	}

	public static void handleSnakeResult(ServerPlayer player, boolean win) {
		SnakeSession session = SNAKE_SESSIONS.remove(player.getUUID());
		if (session == null) {
			return;
		}

		clearSnakeCage(session.level, session.center);

		if (win) {
			player.sendSystemMessage(
				Component.translatable("hardcore.shawarma.bedrock_snake.win").withStyle(ChatFormatting.GREEN)
			);
		} else {
			player.sendSystemMessage(
				Component.translatable("hardcore.shawarma.bedrock_snake.lose").withStyle(ChatFormatting.RED)
			);
			player.kill(session.level);
		}
	}

	private static void tickSnakeSessions(MinecraftServer server) {
		if (SNAKE_SESSIONS.isEmpty()) {
			return;
		}

		long now = server.getTickCount();
		for (Map.Entry<UUID, SnakeSession> entry : new ArrayList<>(SNAKE_SESSIONS.entrySet())) {
			SnakeSession session = entry.getValue();
			if (now < session.deadline) {
				continue;
			}

			SNAKE_SESSIONS.remove(entry.getKey());
			clearSnakeCage(session.level, session.center);

			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player != null) {
				player.sendSystemMessage(
					Component.translatable("hardcore.shawarma.bedrock_snake.timeout").withStyle(ChatFormatting.DARK_RED)
				);
				player.kill(session.level);
			}
		}
	}

	private static void prisonVitalya(ServerLevel level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}

		BlockPos center = player.blockPosition();
		buildPrison(level, center);
		player.teleportTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);

		IronGolem golem = EntityTypes.IRON_GOLEM.spawn(
			level,
			BlockPos.containing(center.getX() + 2.0, center.getY(), center.getZ() + 0.5),
			EntitySpawnReason.EVENT
		);
		if (golem != null) {
			golem.setCustomName(Component.literal("Виталя"));
			golem.setCustomNameVisible(true);
			golem.setTarget(player);
			golem.setPersistentAngerTarget(EntityReference.of(player));
			golem.startPersistentAngerTimer();
			golem.setAggressive(true);
		}
	}

	private static void buildPrison(ServerLevel level, BlockPos center) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				level.setBlockAndUpdate(center.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState());
				level.setBlockAndUpdate(center.offset(x, 3, z), Blocks.STONE_BRICKS.defaultBlockState());

				for (int y = 0; y <= 2; y++) {
					BlockPos pos = center.offset(x, y, z);
					if (Math.abs(x) <= 2 && Math.abs(z) <= 2) {
						level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
					} else {
						level.setBlockAndUpdate(pos, Blocks.IRON_BARS.defaultBlockState());
					}
				}
			}
		}
	}

	private static void skyParkour(ServerLevel level, LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}

		BlockPos origin = player.blockPosition();
		int y = Mth.clamp(origin.getY() + 30, level.getMinY() + 10, level.getMaxY() - 4);
		int x = origin.getX();
		int z = origin.getZ();
		BlockState platform = Blocks.SMOOTH_QUARTZ.defaultBlockState();

		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				placeSkyPlatform(level, new BlockPos(x + dx, y, z + dz), platform);
			}
		}

		int[] offsets = {3, 5, 8, 10, 13, 15, 18};
		for (int offset : offsets) {
			placeSkyPlatform(level, new BlockPos(x + offset, y, z), platform);
		}

		for (int dx = 20; dx <= 22; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				placeSkyPlatform(level, new BlockPos(x + dx, y, z + dz), platform);
			}
		}

		EntityTypes.OAK_BOAT.spawn(
			level,
			BlockPos.containing(x + 21.0, y + 1.0, z + 0.5),
			EntitySpawnReason.COMMAND
		);
		player.teleportTo(x + 0.5, y + 1.0, z + 0.5);
	}

	private static void placeSkyPlatform(ServerLevel level, BlockPos pos, BlockState platform) {
		level.setBlockAndUpdate(pos, platform);
		level.setBlockAndUpdate(pos.above(1), Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(pos.above(2), Blocks.AIR.defaultBlockState());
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

	private record SnakeSession(ServerLevel level, BlockPos center, long deadline) {
	}
}
