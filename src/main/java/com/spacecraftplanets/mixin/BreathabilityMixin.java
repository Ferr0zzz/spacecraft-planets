// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.ship.physics.AtmosphereModel;
import com.spacecraft.survival.Breathability;
import com.spacecraft.survival.SuitSettings;
import com.spacecraftplanets.Planet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** L'air d'une planète est respirable comme sur Terre : jusqu'à ce que la densité devienne trop faible en altitude. */
@Mixin(Breathability.class)
public abstract class BreathabilityMixin {
	@Inject(method = "isBreathable", at = @At("HEAD"), cancellable = true)
	private static void planets$breathable(ResourceKey<Level> dimension, double eyeY, CallbackInfoReturnable<Boolean> cir) {
		if (Planet.byKey(dimension) != null) {
			cir.setReturnValue(AtmosphereModel.density(dimension, eyeY) >= SuitSettings.breathableMinDensity);
		}
	}
}
