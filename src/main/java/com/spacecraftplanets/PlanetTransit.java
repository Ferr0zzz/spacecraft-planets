// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import com.spacecraft.ship.ShipEntity;
import com.spacecraft.ship.ShipManager;
import com.spacecraft.space.earth.EarthLayout;
import com.spacecraft.space.earth.EarthMapping;
import com.spacecraft.space.orbit.OrbitMapping;
import com.spacecraft.space.orbit.OrbitSettings;
import com.spacecraft.space.orbit.ShipTransfer;
import com.spacecraft.space.slice.SpaceSliceLevels;
import com.spacecraft.space.transit.TransitPlan;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entrée / sortie d'orbite des planètes, calquée sur la Terre :
 * - dans l'espace, toucher une face du cube d'une planète (de 2 blocs) fait entrer dans l'atmosphère, au point
 *   de la carte correspondant, avec la rotation de la face (comme la Terre) ;
 * - sur la planète, dépasser l'altitude d'orbite ramène dans l'espace, au-dessus de la face du cube
 *   qui correspond à l'endroit où l'on se trouvait.
 * On réutilise les fonctions de projection de SpaceCraft (EarthMapping / OrbitMapping) avec la disposition de
 * chaque planète, et ShipTransfer pour déplacer les vaisseaux.
 */
final class PlanetTransit {
	private static final Logger LOG = LoggerFactory.getLogger(SpaceCraftPlanets.MOD_ID);
	private static final int COOLDOWN_TICKS = 200;
	private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

	private PlanetTransit() {
	}

	static void reset() {
		COOLDOWN.clear();
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 2 != 0) {
			return;
		}
		long now = server.getTickCount();
		COOLDOWN.values().removeIf(until -> until < now);
		ServerLevel space = SpaceSliceLevels.level(server, 0);
		ResourceKey<Level> spaceKey = SpaceSliceLevels.dimension(0);
		if (space == null || spaceKey == null) {
			return;
		}
		for (Planet planet : Planet.values()) {
			ServerLevel surface = server.getLevel(planet.levelKey);
			if (surface == null) {
				continue;
			}
			// Descente : vaisseaux et joueurs qui touchent le cube dans l'espace.
			for (ShipEntity ship : List.copyOf(ShipManager.get(space).ships())) {
				if (usable(ship) && free(ship, now)) {
					enterShip(ship, planet, surface, now);
				}
			}
			for (ServerPlayer player : List.copyOf(space.players())) {
				if (player.getVehicle() == null && !player.isSpectator() && free(player, now) && !aboard(player)) {
					enterPlayer(player, planet, surface, now);
				}
			}
			// Montée : au-dessus de l'altitude d'orbite.
			double limit = OrbitSettings.toSpaceY();
			for (ShipEntity ship : List.copyOf(ShipManager.get(surface).ships())) {
				if (usable(ship) && free(ship, now) && ship.position().y >= limit) {
					leaveShip(ship, planet, space, spaceKey, now);
				}
			}
			for (ServerPlayer player : List.copyOf(surface.players())) {
				if (player.getVehicle() == null && !player.isSpectator() && free(player, now) && player.getY() >= limit && !aboard(player)) {
					leavePlayer(player, planet, space, spaceKey, now);
				}
			}
		}
	}

	private static boolean usable(ShipEntity ship) {
		return !ship.isRemoved() && !ship.isUnreadable() && !ship.isStaleCopy() && ship.dock().cluster() == null
			&& !ShipTransfer.isArriving(ship);
	}

	/** Un joueur à bord d'un vaisseau suit le vaisseau, il ne passe pas seul. */
	private static boolean aboard(ServerPlayer player) {
		for (ShipEntity ship : ShipManager.get(player.level()).ships()) {
			if (ship.getBoundingBox().inflate(1.0).contains(player.position())) {
				return true;
			}
		}
		return false;
	}

	private static boolean free(Entity entity, long now) {
		return COOLDOWN.getOrDefault(entity.getUUID(), 0L) < now;
	}

	/** Profondeur dans le cube (>= 0 si on touche), ou NaN si trop loin. */
	private static double penetration(EarthLayout layout, AABB box, Vec3 point, double radius) {
		if (EarthMapping.distanceToSurface(layout, point) > radius + 4.0) {
			return Double.NaN;
		}
		Vec3 min = new Vec3(box.minX, box.minY, box.minZ);
		Vec3 max = new Vec3(box.maxX, box.maxY, box.maxZ);
		return EarthMapping.penetration(layout, min, max);
	}

	private static void preload(ServerLevel level, Vec3 at) {
		int cx = BlockPos.containing(at).getX() >> 4;
		int cz = BlockPos.containing(at).getZ() >> 4;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				level.getChunk(cx + dx, cz + dz);
			}
		}
	}

	private static void enterShip(ShipEntity ship, Planet planet, ServerLevel surface, long now) {
		EarthLayout layout = planet.layout();
		double pen = penetration(layout, ship.getBoundingBox(), ship.position(), ship.getBoundingRadius());
		if (Double.isNaN(pen) || pen < EarthLayout.entryPenetration) {
			return;
		}
		TransitPlan plan = OrbitMapping.toOverworld(layout, EarthMapping.entryPoint(layout, ship.position()), pen, planet.levelKey);
		preload(surface, plan.arrival());
		COOLDOWN.put(ship.getUUID(), now + COOLDOWN_TICKS);
		ShipEntity moved = ShipTransfer.transfer(ship, surface, plan.arrival(), plan.rotation(), plan.message());
		if (moved != null) {
			COOLDOWN.put(moved.getUUID(), now + COOLDOWN_TICKS);
		} else {
			LOG.warn("Entrée atmosphérique refusée pour un vaisseau vers {}", planet.id);
		}
	}

	private static void leaveShip(ShipEntity ship, Planet planet, ServerLevel space, ResourceKey<Level> spaceKey, long now) {
		TransitPlan plan = OrbitMapping.toSpace(planet.layout(), ship.position(), spaceKey);
		COOLDOWN.put(ship.getUUID(), now + COOLDOWN_TICKS);
		ShipEntity moved = ShipTransfer.transfer(ship, space, plan.arrival(), plan.rotation(), plan.message());
		if (moved != null) {
			COOLDOWN.put(moved.getUUID(), now + COOLDOWN_TICKS);
		} else {
			LOG.warn("Passage en orbite refusé pour un vaisseau de {}", planet.id);
		}
	}

	private static void enterPlayer(ServerPlayer player, Planet planet, ServerLevel surface, long now) {
		EarthLayout layout = planet.layout();
		double pen = penetration(layout, player.getBoundingBox(), player.position(), 1.0);
		if (Double.isNaN(pen) || pen < EarthLayout.entryPenetration) {
			return;
		}
		TransitPlan plan = OrbitMapping.toOverworld(layout, EarthMapping.entryPoint(layout, player.position()), pen, planet.levelKey);
		preload(surface, plan.arrival());
		move(player, plan, surface, now);
	}

	private static void leavePlayer(ServerPlayer player, Planet planet, ServerLevel space, ResourceKey<Level> spaceKey, long now) {
		TransitPlan plan = OrbitMapping.toSpace(planet.layout(), player.position(), spaceKey);
		move(player, plan, space, now);
	}

	private static void move(ServerPlayer player, TransitPlan plan, ServerLevel dest, long now) {
		Vec3 velocity = plan.rotate(player.getKnownMovement());
		float yaw = player.getYRot();
		float pitch = player.getXRot();
		if (!plan.isIdentity()) {
			Vec3 view = plan.rotate(player.getLookAngle());
			yaw = (float) (Mth.atan2(-view.x, view.z) * 57.29577951308232);
			pitch = (float) (-(Mth.atan2(view.y, Math.sqrt(view.x * view.x + view.z * view.z)) * 57.29577951308232));
		}
		player.resetFallDistance();
		COOLDOWN.put(player.getUUID(), now + COOLDOWN_TICKS);
		ServerPlayer moved = player.teleport(new TeleportTransition(dest, plan.arrival(), velocity, yaw, pitch, TeleportTransition.DO_NOTHING));
		if (moved != null) {
			moved.resetFallDistance();
			COOLDOWN.put(moved.getUUID(), now + COOLDOWN_TICKS);
			if (plan.message() != null) {
				moved.sendOverlayMessage(plan.message());
			}
		}
	}
}
