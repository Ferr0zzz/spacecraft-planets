// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.ship.ShipSettings;
import com.spacecraft.ship.physics.AtmosphereModel;
import com.spacecraft.ship.physics.GravityField;
import com.spacecraftplanets.Planet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Densité d'atmosphère d'une planète : même profil que la Terre. */
@Mixin(AtmosphereModel.class)
public abstract class AtmosphereModelMixin {
	@Inject(method = "density(Lnet/minecraft/resources/ResourceKey;D)D", at = @At("HEAD"), cancellable = true)
	private static void planets$density(ResourceKey<Level> dimension, double y, CallbackInfoReturnable<Double> cir) {
		Planet planet = Planet.byKey(dimension);
		if (planet != null) {
			cir.setReturnValue(planet.airless ? 0.0 : GravityField.altitudeFactor(y, ShipSettings.atmosphereFullUntilY, ShipSettings.atmosphereZeroY));
		}
	}
}
