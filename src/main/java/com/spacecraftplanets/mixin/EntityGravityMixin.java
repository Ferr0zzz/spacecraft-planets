// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.ship.ShipSettings;
import com.spacecraft.ship.physics.GravityField;
import com.spacecraft.space.EntityGravity;
import com.spacecraftplanets.Planet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gravité des joueurs et entités sur une planète : propre à chacune. */
@Mixin(EntityGravity.class)
public abstract class EntityGravityMixin {
	@Inject(method = "factor(Lnet/minecraft/resources/ResourceKey;D)D", at = @At("HEAD"), cancellable = true)
	private static void planets$factor(ResourceKey<Level> dimension, double y, CallbackInfoReturnable<Double> cir) {
		Planet planet = Planet.byKey(dimension);
		if (planet != null) {
			cir.setReturnValue(planet.gravity * (y <= ShipSettings.gravityFullUntilY ? 1.0
				: GravityField.altitudeFactor(y, ShipSettings.gravityFullUntilY, ShipSettings.orbitAltitudeY)));
		}
	}
}
