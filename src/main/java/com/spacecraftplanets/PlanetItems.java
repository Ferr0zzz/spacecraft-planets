// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Ressources, nourriture et modules de protection des planètes. */
public final class PlanetItems {
	public static final Item SPORE_ESSENCE = item("spore_essence", new Item.Properties());
	public static final Item CRYO_SHARD = item("cryo_shard", new Item.Properties());
	public static final Item EMBER_CORE = item("ember_core", new Item.Properties());
	public static final Item ABYSS_PEARL = item("abyss_pearl", new Item.Properties());
	public static final Item SPORE_FRUIT = item("spore_fruit",
		new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.4F).build()));
	public static final Item LANTERN_FRUIT = item("lantern_fruit",
		new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.5F).build()));
	/** Modules de protection : il suffit de les avoir dans l'inventaire. */
	public static final Item TOXIN_FILTER = item("toxin_filter", new Item.Properties().stacksTo(1));
	public static final Item THERMAL_LINER = item("thermal_liner", new Item.Properties().stacksTo(1));
	public static final Item HEAT_SHIELD = item("heat_shield", new Item.Properties().stacksTo(1));
	public static final Item INSULATOR_CORE = item("insulator_core", new Item.Properties().stacksTo(1));

	/** Butin des titans et objets avancés. */
	public static final Item SPORE_HEART = item("spore_heart", new Item.Properties());
	public static final Item FROST_HEART = item("frost_heart", new Item.Properties());
	public static final Item MAGMA_HEART = item("magma_heart", new Item.Properties().fireResistant());
	public static final Item ABYSS_HEART = item("abyss_heart", new Item.Properties());
	public static final Item UNIVERSAL_MODULE = item("universal_module", new Item.Properties().stacksTo(1).fireResistant());
	public static final Item WEATHER_RADAR = item("weather_radar", new Item.Properties().stacksTo(1), PlanetGadgets.Radar::new);
	public static final Item STORM_TOTEM = item("storm_totem", new Item.Properties().stacksTo(16), PlanetGadgets.Totem::new);

	// Aridia, Umbra, Selene
	public static final Item SOLAR_AMBER = item("solar_amber", new Item.Properties());
	public static final Item VOID_SHARD = item("void_shard", new Item.Properties());
	public static final Item HELIUM_PEARL = item("helium_pearl", new Item.Properties());
	public static final Item COOLING_VEST = item("cooling_vest", new Item.Properties().stacksTo(1));
	public static final Item LUMEN_CHARM = item("lumen_charm", new Item.Properties().stacksTo(1));
	public static final Item METEOR_PLATING = item("meteor_plating", new Item.Properties().stacksTo(1));
	public static final Item DUNE_HEART = item("dune_heart", new Item.Properties());
	public static final Item UMBRA_HEART = item("umbra_heart", new Item.Properties());
	public static final Item LUNAR_HEART = item("lunar_heart", new Item.Properties());

	/** Exploration : scanner de signaux, fragments des balises anciennes et leur récompense. */
	public static final Item SIGNAL_SCANNER = item("signal_scanner", new Item.Properties().stacksTo(1), PlanetScanner.Scanner::new);
	public static final Item SIGNAL_FRAGMENT = item("signal_fragment", new Item.Properties().fireResistant());
	public static final Item STELLAR_BEACON = item("stellar_beacon", new Item.Properties().stacksTo(1).fireResistant(),
		PlanetScanner.JumpBeacon::new);

	private PlanetItems() {
	}

	static void init() {
	}

	static boolean carries(ServerPlayer player, Item module) {
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			ItemStack stack = player.getInventory().getItem(i);
			if (!stack.isEmpty() && stack.is(module)) {
				return true;
			}
		}
		return false;
	}

	private static Item item(String name, Item.Properties properties) {
		return item(name, properties, Item::new);
	}

	private static Item item(String name, Item.Properties properties, java.util.function.Function<Item.Properties, Item> factory) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		PlanetBlocks.ITEMS.add(item);
		return item;
	}
}
