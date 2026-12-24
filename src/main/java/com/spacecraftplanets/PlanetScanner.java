// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import com.spacecraft.space.slice.SpaceSliceLevels;
import com.spacecraft.space.slice.SpaceSlices;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Le scanner de signaux (l'affichage est côté client : {@code client/ScannerHud}) et la Balise de saut.
 */
public final class PlanetScanner {
	/** Branché par le client : le clic droit change la fréquence écoutée. */
	public static Consumer<Player> clientUse = player -> {
	};

	private PlanetScanner() {
	}

	public static boolean holding(Player player) {
		return player.getMainHandItem().is(PlanetItems.SIGNAL_SCANNER) || player.getOffhandItem().is(PlanetItems.SIGNAL_SCANNER);
	}

	static final class Scanner extends Item {
		Scanner(Item.Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (level.isClientSide()) {
				clientUse.accept(player);
			}
			return InteractionResult.SUCCESS;
		}
	}

	/**
	 * Récompense des sept fragments : dans l'espace, à pied, saute en orbite de la planète découverte que l'on regarde.
	 */
	static final class JumpBeacon extends Item {
		private static final int COOLDOWN = 20 * 60;

		JumpBeacon(Item.Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (!(player instanceof ServerPlayer p)) {
				return InteractionResult.SUCCESS;
			}
			ItemStack stack = p.getItemInHand(hand);
			ServerLevel space = SpaceSliceLevels.level(p.level().getServer(), 0);
			var slice = SpaceSliceLevels.indexOf(p.level());
			if (space == null || slice.isEmpty() || p.getVehicle() != null) {
				p.sendOverlayMessage(Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".jump.fail"));
				return InteractionResult.FAIL;
			}
			Vec3 from = new Vec3(p.getX(), SpaceSlices.toGlobalY(slice.getAsInt(), p.getEyeY()), p.getZ());
			Vec3 look = p.getLookAngle();
			Planet best = null;
			double bestDot = Math.cos(Math.toRadians(20.0));
			for (Planet planet : Planet.values()) {
				double dot = planet.orbitCenter().subtract(from).normalize().dot(look);
				if (dot > bestDot && PlanetDiscovery.isDiscovered(p, planet)) {
					bestDot = dot;
					best = planet;
				}
			}
			if (best == null) {
				p.sendOverlayMessage(Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".jump.no_target"));
				return InteractionResult.FAIL;
			}
			// On arrive du côté d'où l'on vient, à 200 blocs de la face du cube.
			Vec3 center = best.orbitCenter();
			Vec3 to = center.subtract(look.scale(Planet.HALF_SIZE * 1.75 + 200.0));
			// Borne : rester dans la tranche spatiale 0, sans rabattre l'arrivée à l'intérieur du cube.
			double y = Math.max(-1900.0, Math.min(1900.0, to.y));
			p.getCooldowns().addCooldown(stack, COOLDOWN);
			p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PORTAL_TRAVEL, SoundSource.PLAYERS, 0.4F, 1.6F);
			p.teleport(new net.minecraft.world.level.portal.TeleportTransition(space, new Vec3(to.x, y, to.z), Vec3.ZERO, p.getYRot(),
				p.getXRot(), net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
			p.resetFallDistance();
			return InteractionResult.SUCCESS;
		}
	}
}
