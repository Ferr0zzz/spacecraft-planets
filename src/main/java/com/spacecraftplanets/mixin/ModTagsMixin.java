// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.spacecraft.registry.ModTags;
import com.spacecraftplanets.PlanetBlocks;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** La Cryoglace ne vaut que 27 unités de glace pour le générateur oxygène/hydrogène (glace compacte : 9, glace bleue : 81) : ni plus efficace ni plus abondante que la glace bleue. */
@Mixin(ModTags.class)
public abstract class ModTagsMixin {
	@Inject(method = "iceUnits", at = @At("HEAD"), cancellable = true)
	private static void planets$cryoIce(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
		if (!stack.isEmpty() && stack.is(PlanetBlocks.CRYO_ICE.asItem())) {
			cir.setReturnValue(27);
		}
	}
}
