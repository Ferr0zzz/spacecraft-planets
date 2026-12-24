// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * /planet <nom> : téléporte au sol de la planète. /planet reveal : découvre toutes les planètes.
 * /planet space <nom> : téléporte en orbite près du cube de la planète.
 */
final class PlanetCommand {
	private PlanetCommand() {
	}

	static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("planet")
			.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
		for (Planet planet : Planet.values()) {
			root.then(Commands.literal(planet.id).executes(ctx -> go(ctx, planet)));
		}
		for (Planet planet : Planet.values()) {
			root.then(Commands.literal("space").then(spaceNodes(planet)));
		}
		for (PlanetWeather.Event event : PlanetWeather.Event.values()) {
			root.then(Commands.literal("weather").then(Commands.literal(event.planet.id)
				.then(Commands.literal(event.id).executes(ctx -> {
					PlanetWeather.force(ctx.getSource().getServer(), event.planet, event);
					return 1;
				}))));
		}
		root.then(Commands.literal("weather").then(Commands.literal("clear").executes(ctx -> {
			for (Planet planet : Planet.values()) {
				PlanetWeather.force(ctx.getSource().getServer(), planet, null);
			}
			return 1;
		})));
		root.then(Commands.literal("reveal").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayerOrException();
			for (Planet planet : Planet.values()) {
				PlanetDiscovery.discover(player, planet);
			}
			return 1;
		}));
		dispatcher.register(root);
	}

	/** /planet space <nom> : téléporte en orbite, près du corps de la planète. */
	private static LiteralArgumentBuilder<CommandSourceStack> spaceNodes(Planet planet) {
		return Commands.literal(planet.id).executes(ctx -> orbit(ctx, planet));
	}

	private static int orbit(CommandContext<CommandSourceStack> ctx, Planet planet) throws CommandSyntaxException {
		CommandSourceStack source = ctx.getSource();
		source.getPlayerOrException();
		ServerLevel space = com.spacecraft.space.slice.SpaceSliceLevels.level(source.getServer(), 0);
		if (space == null) {
			source.sendFailure(Component.literal("Dimension spatiale (tranche 0) introuvable."));
			return 0;
		}
		net.minecraft.world.phys.Vec3 center = planet.orbitCenter();
		double x = center.x + Planet.HALF_SIZE + 200.0;
		String cmd = "execute in " + space.dimension().identifier() + " run tp @s " + (int) x + " " + (int) center.y + " " + (int) center.z;
		source.getServer().getCommands().performPrefixedCommand(source, cmd);
		return 1;
	}

	private static int go(CommandContext<CommandSourceStack> ctx, Planet planet) throws CommandSyntaxException {
		CommandSourceStack source = ctx.getSource();
		ServerPlayer player = source.getPlayerOrException();
		MinecraftServer server = source.getServer();
		ServerLevel target = server.getLevel(planet.levelKey);
		if (target == null) {
			source.sendFailure(Component.literal("Dimension introuvable : " + planet.levelKey.identifier()));
			return 0;
		}
		for (int i = 0; i < 80; i++) {
			double angle = i * 2.4;
			int x = (int) (Math.cos(angle) * i * 24);
			int z = (int) (Math.sin(angle) * i * 24);
			target.getChunk(x >> 4, z >> 4);
			int floor = target.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
			int surface = target.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			if (surface != floor) {
				continue; // liquide : on cherche de la terre ferme
			}
			BlockState ground = target.getBlockState(new net.minecraft.core.BlockPos(x, floor - 1, z));
			if (ground.isAir()) {
				continue;
			}
			String cmd = "execute in " + planet.levelKey.identifier() + " run tp @s " + x + " " + (floor + 2) + " " + z;
			server.getCommands().performPrefixedCommand(source, cmd);
			source.sendSuccess(() -> Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".teleported",
				Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".planet." + planet.id)), false);
			return 1;
		}
		source.sendFailure(Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".nospot"));
		return 0;
	}
}
