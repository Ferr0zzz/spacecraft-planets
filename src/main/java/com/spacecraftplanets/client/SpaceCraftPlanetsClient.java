// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.client;

import com.spacecraftplanets.Fauna;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.BatRenderer;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.CodRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.PhantomRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.EndermiteRenderer;
import net.minecraft.client.renderer.entity.GuardianRenderer;
import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.SilverfishRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;

/**
 * Rendu PLACEHOLDER : chaque créature réutilise le modèle de son mob vanilla.
 * Pour un modèle Blockbench perso, remplace la ligne correspondante par ton propre renderer.
 */
public final class SpaceCraftPlanetsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		PlanetMapsClient.init();
		PlanetWeatherHud.init();
		ScannerHud.init();
		EntityRendererRegistry.register(Fauna.SPORE_HOPPER, RabbitRenderer::new);
		EntityRendererRegistry.register(Fauna.VENOM_STALKER, SpiderRenderer::new);
		EntityRendererRegistry.register(Fauna.FROST_YAK, SheepRenderer::new);
		EntityRendererRegistry.register(Fauna.ICE_WISP, BatRenderer::new);
		EntityRendererRegistry.register(Fauna.CINDER_CRAWLER, SilverfishRenderer::new);
		EntityRendererRegistry.register(Fauna.ASH_DRAKE, BeeRenderer::new);
		EntityRendererRegistry.register(Fauna.GLOW_RAY, CodRenderer::new);
		EntityRendererRegistry.register(Fauna.ABYSS_ANGLER, GuardianRenderer::new);
		EntityRendererRegistry.register(Fauna.MOSS_SLOTH, CowRenderer::new);
		EntityRendererRegistry.register(Fauna.BLIZZARD_WRAITH, PhantomRenderer::new);
		EntityRendererRegistry.register(Fauna.MAGMA_HOG, PigRenderer::new);
		EntityRendererRegistry.register(Fauna.TIDE_CRAB, EndermiteRenderer::new);
		// Titans : mêmes modèles, agrandis par l'attribut d'échelle.
		EntityRendererRegistry.register(Fauna.SPORE_MATRIARCH, SpiderRenderer::new);
		EntityRendererRegistry.register(Fauna.FROST_SOVEREIGN, PhantomRenderer::new);
		EntityRendererRegistry.register(Fauna.MAGMA_COLOSSUS, EndermiteRenderer::new);
		EntityRendererRegistry.register(Fauna.ABYSS_LEVIATHAN, GuardianRenderer::new);
		EntityRendererRegistry.register(Fauna.DUNE_HOPPER, RabbitRenderer::new);
		EntityRendererRegistry.register(Fauna.SAND_SCORPION, SpiderRenderer::new);
		EntityRendererRegistry.register(Fauna.SHADE_MOTH, BatRenderer::new);
		EntityRendererRegistry.register(Fauna.VOID_STALKER, SpiderRenderer::new);
		EntityRendererRegistry.register(Fauna.MOON_HOPPER, RabbitRenderer::new);
		EntityRendererRegistry.register(Fauna.REGOLITH_MITE, EndermiteRenderer::new);
		EntityRendererRegistry.register(Fauna.SCORPION_EMPEROR, SpiderRenderer::new);
		EntityRendererRegistry.register(Fauna.SHADOW_DEVOURER, PhantomRenderer::new);
		EntityRendererRegistry.register(Fauna.REGOLITH_COLOSSUS, SilverfishRenderer::new);
	}
}
