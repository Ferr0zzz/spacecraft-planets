// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class SpaceCraftPlanets implements ModInitializer {
	public static final String MOD_ID = "spacecraft_planets";
	public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		PlanetBlocks.init();
		PlanetMapPayload.register();
		PlanetWeatherPayload.register();
		PlanetSyncPayload.register();
		PlanetDiscoverPayload.register();
		PlanetDiscovery.init();
		PlanetMaps.init();
		Fauna.init();
		ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
			Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, tabKey,
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup." + MOD_ID))
				.icon(() -> new ItemStack(PlanetBlocks.SYLVARA_MOSS))
				.displayItems((parameters, output) -> PlanetBlocks.ITEMS.forEach(output::accept))
				.build());
		ServerChunkEvents.CHUNK_LOAD.register(PlanetDecorator::onChunkLoad);
		ServerTickEvents.END_SERVER_TICK.register(PlanetDecorator::tick);
		ServerTickEvents.END_SERVER_TICK.register(PlanetTransit::tick);
		ServerTickEvents.END_SERVER_TICK.register(PlanetWeather::tick);
		ServerTickEvents.END_SERVER_TICK.register(PlanetTitans::tick);
		// Ces états sont statiques : sans remise à zéro, ils passeraient d'un monde solo à l'autre.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			PlanetDecorator.reset();
			PlanetTransit.reset();
			PlanetWeather.reset();
			PlanetGadgets.reset();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> PlanetCommand.register(dispatcher));
	}
}
