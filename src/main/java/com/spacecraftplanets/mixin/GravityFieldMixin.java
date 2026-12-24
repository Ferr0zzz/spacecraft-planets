// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.ship.ShipSettings;
import com.spacecraft.ship.physics.GravityField;
import com.spacecraftplanets.Planet;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gravité des vaisseaux sur une planète : identique à la Terre (décroît avec l'altitude jusqu'à l'orbite). */
@Mixin(GravityField.class)
public abstract class GravityFieldMixin {
	@Inject(method = "magnitude", at = @At("HEAD"), cancellable = true)
	private static void planets$magnitude(Level level, double y, CallbackInfoReturnable<Double> cir) {
		Planet planet = Planet.byKey(level.dimension());
		if (planet != null) {
			cir.setReturnValue(9.81 * planet.gravity * GravityField.altitudeFactor(y, ShipSettings.gravityFullUntilY, ShipSettings.orbitAltitudeY));
		}
	}
}
