// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.mojang.blaze3d.textures.GpuTextureView;
import com.spacecraft.client.render.space.EarthTextures;
import com.spacecraftplanets.client.PlanetMapsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pendant le dessin d'une planète, le cube "Terre" utilise la carte de la planète. */
@Mixin(EarthTextures.class)
public abstract class EarthTexturesMixin {
	@Inject(method = "earthView", at = @At("HEAD"), cancellable = true)
	private static void planets$view(CallbackInfoReturnable<GpuTextureView> cir) {
		if (PlanetMapsClient.override != null) {
			cir.setReturnValue(PlanetMapsClient.override);
		}
	}
}
