// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.space.AsteroidField;
import com.spacecraft.space.earth.EarthLayout;
import com.spacecraft.space.earth.EarthMapping;
import com.spacecraftplanets.Planet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Aucun astéroïde dans les cubes des planètes ni juste autour, comme pour la Terre. */
@Mixin(AsteroidField.class)
public abstract class AsteroidFieldMixin {
	@Redirect(method = "clearOfEarthAndStart",
		at = @At(value = "INVOKE",
			target = "Lcom/spacecraft/space/earth/EarthMapping;distanceToSurface(Lcom/spacecraft/space/earth/EarthLayout;DDD)D"))
	private static double planets$clear(EarthLayout earth, double x, double y, double z) {
		double nearest = EarthMapping.distanceToSurface(earth, x, y, z);
		for (Planet planet : Planet.values()) {
			nearest = Math.min(nearest, EarthMapping.distanceToSurface(planet.layout(), x, y, z));
		}
		return nearest;
	}
}
