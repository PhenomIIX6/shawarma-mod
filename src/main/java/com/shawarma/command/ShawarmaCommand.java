package com.shawarma.command;

import com.shawarma.ShawarmaConfig;
import com.shawarma.ShawarmaMode;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

import java.util.Optional;

public final class ShawarmaCommand {
	private ShawarmaCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("shawarma")
				.then(Commands.literal("mode")
					.executes(context -> showMode(context.getSource()))
					.then(Commands.argument("mode", StringArgumentType.word())
						.suggests((context, builder) -> {
							for (ShawarmaMode mode : ShawarmaMode.values()) {
								builder.suggest(mode.id());
							}
							return builder.buildFuture();
						})
						.requires(source -> {
							var server = source.getServer();
							// Minecraft serializes the command tree with a dummy source
							// whose getServer() is null. Never dereference it blindly.
							return server == null
								|| server.isSingleplayer()
								|| source.permissions().hasPermission(Permissions.COMMANDS_MODERATOR);
						})
						.executes(context -> setMode(
							context.getSource(),
							StringArgumentType.getString(context, "mode")
						)))));
		});
	}

	private static int showMode(CommandSourceStack source) {
		source.sendSuccess(
			() -> Component.translatable(
				"command.shawarma.mode.current",
				Component.translatable(ShawarmaConfig.getMode().translationKey())
			),
			false
		);
		return 1;
	}

	private static int setMode(CommandSourceStack source, String modeName) {
		Optional<ShawarmaMode> mode = ShawarmaMode.byId(modeName);
		if (mode.isEmpty()) {
			source.sendFailure(Component.translatable("command.shawarma.mode.invalid", modeName));
			return 0;
		}

		ShawarmaConfig.setMode(mode.get());
		source.sendSuccess(
			() -> Component.translatable(
				"command.shawarma.mode.set",
				Component.translatable(mode.get().translationKey())
			),
			true
		);
		return 1;
	}
}
