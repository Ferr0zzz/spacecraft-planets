// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.gps.GpsSelection;
import com.spacecraft.gps.GpsService;
import com.spacecraft.gps.personal.PersonalGpsService;
import com.spacecraft.network.payload.GpsMarkersPayload;
import com.spacecraft.space.slice.SpaceSliceLevels;
import com.spacecraftplanets.Planet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Ajoute les planètes découvertes au GPS (HUD), comme le Soleil et la Terre : un marqueur avec le nom et la distance,
 * visible de partout dans l'espace, sans émetteur.
 */
@Mixin(GpsService.class)
public abstract class GpsServiceMixin {
	@Redirect(method = "update",
		at = @At(value = "INVOKE",
			target = "Lcom/spacecraft/gps/personal/PersonalGpsService;markers(Lnet/minecraft/server/level/ServerPlayer;)Ljava/util/List;"))
	private static List<GpsMarkersPayload.Marker> planets$addPlanets(ServerPlayer player) {
		List<GpsMarkersPayload.Marker> all = new ArrayList<>(PersonalGpsService.markers(player));
		ResourceKey<Level> orbit = SpaceSliceLevels.dimension(0);
		if (orbit == null) {
			return all;
		}
		for (Planet planet : Planet.values()) {
			Vec3 seen = GpsSelection.positionFrom(orbit, planet.orbitCenter(), player.level().dimension(), player.getY(),
				SpaceSliceLevels.range());
			if (seen != null && com.spacecraftplanets.PlanetDiscovery.isDiscovered(player, planet)) {
				all.add(new GpsMarkersPayload.Marker(0x5C9A0000L + planet.ordinal(), GpsMarkersPayload.MarkerKind.ANTENNA, 0,
					planet.gpsName, seen, Optional.empty(), Vec3.ZERO));
			}
		}
		return all;
	}
}
