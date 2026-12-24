// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

/** Tous les blocs de l'addon (identifiants alignés sur tools/gen_assets.py). */
public final class PlanetBlocks {
	static final List<Item> ITEMS = new ArrayList<>();

	// Sylvara (jungle toxique)
	public static final Block SYLVARA_MOSS = block("sylvara_moss", Block::new, Properties.of().strength(0.6F).sound(SoundType.MOSS));
	public static final Block SYLVARA_FERN = block("sylvara_fern", PlantBlock::new, plant(6, SoundType.MOSS_CARPET));
	public static final Block SYLVARA_LOG = block("sylvara_log", RotatedPillarBlock::new, Properties.of().strength(2.0F).sound(SoundType.WOOD));
	public static final Block SYLVARA_LEAVES = block("sylvara_leaves", Block::new,
		Properties.of().strength(0.2F).sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> 3)
			.isViewBlocking(Blocks::never).isSuffocating(Blocks::never));

	// Cryon (glace)
	public static final Block CRYON_FROST = block("cryon_frost", Block::new, Properties.of().strength(0.5F).sound(SoundType.SNOW));
	public static final Block FROST_BLOOM = block("frost_bloom", PlantBlock::new, plant(5, SoundType.GLASS));
	public static final Block CRYON_CRYSTAL = block("cryon_crystal", Block::new,
		Properties.of().strength(1.5F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 8)
			.isViewBlocking(Blocks::never).isSuffocating(Blocks::never));
	public static final Block FROST_CORE = block("frost_core", Block::new, Properties.of().strength(2.0F).sound(SoundType.GLASS).lightLevel(s -> 12));

	// Pyrax (désert volcanique)
	public static final Block PYRAX_ASH = block("pyrax_ash", Block::new, Properties.of().strength(0.5F).sound(SoundType.SAND));
	public static final Block MAGMA_BLOOM = block("magma_bloom", PlantBlock::new, plant(10, SoundType.NETHER_WART));
	public static final Block PYRAX_PILLAR = block("pyrax_pillar", RotatedPillarBlock::new, Properties.of().strength(3.0F, 6.0F).sound(SoundType.BASALT));
	public static final Block EMBER_STONE = block("ember_stone", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE).lightLevel(s -> 12));

	// Thalassa (océan bioluminescent)
	public static final Block THALASSA_SAND = block("thalassa_sand", Block::new, Properties.of().strength(0.5F).sound(SoundType.SAND).lightLevel(s -> 3));
	public static final Block GLOW_ANEMONE = block("glow_anemone", PlantBlock::new, plant(9, SoundType.WET_GRASS));
	public static final Block LUMINOUS_CORAL = block("luminous_coral", Block::new, Properties.of().strength(1.0F).sound(SoundType.CORAL_BLOCK).lightLevel(s -> 8));
	public static final Block ABYSSAL_CORAL = block("abyssal_coral", Block::new, Properties.of().strength(1.0F).sound(SoundType.CORAL_BLOCK).lightLevel(s -> 12));

	// Ajouts : identité des planètes
	/** Glace de Cryon : ne fond pas, se récolte entière avec n'importe quel outil, résiste aux explosions ; ne vaut que 27 unités de glace pour le générateur d'hydrogène. */
	public static final Block CRYO_ICE = block("cryo_ice", Block::new,
		Properties.of().strength(2.5F, 1200.0F).sound(SoundType.GLASS).friction(0.98F).lightLevel(s -> 4));
	public static final Block SPORE_POD = block("spore_pod", PlantBlock::new, plant(7, SoundType.MOSS_CARPET));
	public static final Block SULFUR_BLOCK = block("sulfur_block", Block::new, Properties.of().strength(1.5F, 6.0F).sound(SoundType.STONE));
	public static final Block TIDE_LANTERN = block("tide_lantern", PlantBlock::new, plant(13, SoundType.WET_GRASS));

	public static final Block SYLVARA_ORE = block("sylvara_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 4));
	public static final Block CRYON_ORE = block("cryon_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 5));
	public static final Block PYRAX_ORE = block("pyrax_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 7));
	public static final Block THALASSA_ORE = block("thalassa_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 6));

	// Construction : briques et lampes de chaque planète
	public static final Block SYLVARA_BRICKS = block("sylvara_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block SYLVARA_LAMP = block("sylvara_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));
	public static final Block CRYON_BRICKS = block("cryon_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block CRYON_LAMP = block("cryon_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));
	public static final Block PYRAX_BRICKS = block("pyrax_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block PYRAX_LAMP = block("pyrax_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));
	public static final Block THALASSA_BRICKS = block("thalassa_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block THALASSA_LAMP = block("thalassa_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));

	// Aridia (désert de dunes)
	public static final Block ARIDIA_SAND = block("aridia_sand", Block::new, Properties.of().strength(0.5F).sound(SoundType.SAND));
	public static final Block SUN_THORN = block("sun_thorn", PlantBlock::new, plant(4, SoundType.WOOD));
	public static final Block ARIDIA_ROCK = block("aridia_rock", Block::new, Properties.of().strength(1.8F, 6.0F).sound(SoundType.STONE));
	public static final Block AMBER_CRYSTAL = block("amber_crystal", Block::new,
		Properties.of().strength(1.5F).sound(SoundType.AMETHYST).lightLevel(s -> 11));
	public static final Block ARIDIA_ORE = block("aridia_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 5));
	public static final Block ARIDIA_BRICKS = block("aridia_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block ARIDIA_LAMP = block("aridia_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));

	// Umbra (monde sombre aux îles flottantes)
	public static final Block UMBRA_SOIL = block("umbra_soil", Block::new, Properties.of().strength(0.6F).sound(SoundType.SCULK));
	public static final Block VOID_LILY = block("void_lily", PlantBlock::new, plant(10, SoundType.MOSS_CARPET));
	public static final Block VOID_CRYSTAL = block("void_crystal", Block::new,
		Properties.of().strength(2.0F, 6.0F).sound(SoundType.AMETHYST).lightLevel(s -> 7));
	public static final Block STAR_GLASS = block("star_glass", Block::new,
		Properties.of().strength(1.0F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 14)
			.isViewBlocking(Blocks::never).isSuffocating(Blocks::never));
	public static final Block UMBRA_ORE = block("umbra_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 6));
	public static final Block UMBRA_BRICKS = block("umbra_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block UMBRA_LAMP = block("umbra_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));

	// Selene (lune sans atmosphère)
	public static final Block SELENE_REGOLITH = block("selene_regolith", Block::new, Properties.of().strength(0.5F).sound(SoundType.SAND));
	public static final Block LUNAR_BLOOM = block("lunar_bloom", PlantBlock::new, plant(8, SoundType.AMETHYST));
	public static final Block MOON_ROCK = block("moon_rock", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block HELIUM_CRYSTAL = block("helium_crystal", Block::new,
		Properties.of().strength(1.5F).sound(SoundType.AMETHYST).lightLevel(s -> 13));
	public static final Block SELENE_ORE = block("selene_ore", Block::new, Properties.of().strength(3.0F, 3.0F).sound(SoundType.STONE).lightLevel(s -> 6));
	public static final Block SELENE_BRICKS = block("selene_bricks", Block::new, Properties.of().strength(2.0F, 6.0F).sound(SoundType.STONE));
	public static final Block SELENE_LAMP = block("selene_lamp", Block::new, Properties.of().strength(0.8F).sound(SoundType.GLASS).lightLevel(s -> 15));

	private PlanetBlocks() {
	}

	/** Force le chargement de la classe (donc l'enregistrement des blocs). */
	static void init() {
		PlanetItems.init();
	}

	private static Properties plant(int light, SoundType sound) {
		ToIntFunction<net.minecraft.world.level.block.state.BlockState> l = s -> light;
		return Properties.of().noCollision().noOcclusion().instabreak().sound(sound).lightLevel(l);
	}

	private static Block block(String name, Function<Properties, Block> factory, Properties properties) {
		Identifier id = Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, name);
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
		Item item = Registry.register(BuiltInRegistries.ITEM, itemKey,
			new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
		ITEMS.add(item);
		return block;
	}
}
