// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import com.spacecraft.space.earth.EarthLayout;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Les sept planètes, leurs blocs exclusifs et leurs caractéristiques. */
public enum Planet {
	SYLVARA("sylvara", Style.JUNGLE, PlanetBlocks.SYLVARA_MOSS, Blocks.MUD, Blocks.CLAY,
		PlanetBlocks.SYLVARA_FERN, PlanetBlocks.SYLVARA_LOG, PlanetBlocks.SYLVARA_LEAVES, false, 1.0, false, 71.3, 1.0F),
	CRYON("cryon", Style.SPIRE, PlanetBlocks.CRYON_FROST, Blocks.PACKED_ICE, Blocks.PACKED_ICE,
		PlanetBlocks.FROST_BLOOM, PlanetBlocks.CRYON_CRYSTAL, PlanetBlocks.FROST_CORE, false, 0.9, false, 88.6, 1.6F),
	PYRAX("pyrax", Style.PYLON, PlanetBlocks.PYRAX_ASH, Blocks.BASALT, Blocks.BLACKSTONE,
		PlanetBlocks.MAGMA_BLOOM, PlanetBlocks.PYRAX_PILLAR, PlanetBlocks.EMBER_STONE, true, 1.2, false, 96.4, 0.6F),
	THALASSA("thalassa", Style.CORAL, PlanetBlocks.THALASSA_SAND, Blocks.SANDSTONE, PlanetBlocks.THALASSA_SAND,
		PlanetBlocks.GLOW_ANEMONE, PlanetBlocks.LUMINOUS_CORAL, PlanetBlocks.ABYSSAL_CORAL, false, 1.0, false, 104.2, 1.2F),
	ARIDIA("aridia", Style.DUNE, PlanetBlocks.ARIDIA_SAND, Blocks.SANDSTONE, Blocks.TERRACOTTA,
		PlanetBlocks.SUN_THORN, PlanetBlocks.ARIDIA_ROCK, PlanetBlocks.AMBER_CRYSTAL, false, 1.0, false, 112.9, 0.8F),
	UMBRA("umbra", Style.VOID, PlanetBlocks.UMBRA_SOIL, Blocks.DEEPSLATE, Blocks.SCULK,
		PlanetBlocks.VOID_LILY, PlanetBlocks.VOID_CRYSTAL, PlanetBlocks.STAR_GLASS, false, 0.55, false, 121.7, 0.5F),
	SELENE("selene", Style.CRATER, PlanetBlocks.SELENE_REGOLITH, Blocks.TUFF, Blocks.SMOOTH_BASALT,
		PlanetBlocks.LUNAR_BLOOM, PlanetBlocks.MOON_ROCK, PlanetBlocks.HELIUM_CRYSTAL, false, 0.22, true, 133.5, 1.9F);

	/** Demi-arête du cube (la Terre fait 1024). */
	public static final double HALF_SIZE = 768.0;

	public enum Style { JUNGLE, SPIRE, PYLON, CORAL, DUNE, VOID, CRATER }

	public final String id;
	public final Style style;
	public final Block top;
	public final Block sub;
	public final Block floor;
	public final Block plant;
	public final Block structA;
	public final Block structB;
	/** L'eau de la planète est remplacée par de la lave. */
	public final boolean lava;
	/** Gravité en g. */
	public final double gravity;
	/** Aucune atmosphère : combinaison obligatoire, ni nuages ni halo vus de l'espace. */
	public final boolean airless;
	/** Fréquence du signal capté par le scanner (MHz) et hauteur de son bip. */
	public final double frequency;
	public final float pitch;
	public final ResourceKey<Level> levelKey;
	/** Nom affiché sur le GPS. */
	public final String gpsName;
	/** Cube de la planète dans l'espace (tranche 0), même principe que la Terre. Placé selon la graine du monde. */
	private volatile EarthLayout layout;
	private volatile int beaconX;
	private volatile int beaconZ;

	Planet(String id, Style style, Block top, Block sub, Block floor, Block plant, Block a, Block b, boolean lava, double gravity,
			boolean airless, double frequency, float pitch) {
		double angle = Math.PI * 2.0 * ordinal() / 7.0;
		place(Math.cos(angle) * 6000.0, 0.0, Math.sin(angle) * 6000.0);
		this.id = id;
		this.gpsName = Character.toUpperCase(id.charAt(0)) + id.substring(1);
		this.style = style;
		this.top = top;
		this.sub = sub;
		this.floor = floor;
		this.plant = plant;
		this.structA = a;
		this.structB = b;
		this.lava = lava;
		this.gravity = gravity;
		this.airless = airless;
		this.frequency = frequency;
		this.pitch = pitch;
		this.levelKey = ResourceKey.create(Registries.DIMENSION,
			Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, id));
	}

	public void place(double x, double y, double z) {
		layout = new EarthLayout(x, y, z, HALF_SIZE, EarthLayout.MAP_SCALE, 0.0, 0.0);
	}

	public void placeBeacon(int x, int z) {
		beaconX = x;
		beaconZ = z;
	}

	public EarthLayout layout() {
		return layout;
	}

	public Vec3 orbitCenter() {
		EarthLayout l = layout;
		return new Vec3(l.centerX(), l.centerY(), l.centerZ());
	}

	public int beaconX() {
		return beaconX;
	}

	public int beaconZ() {
		return beaconZ;
	}

	public static Planet byKey(ResourceKey<Level> key) {
		for (Planet p : values()) {
			if (p.levelKey.equals(key)) {
				return p;
			}
		}
		return null;
	}

	public static Planet of(ServerLevel level) {
		return byKey(level.dimension());
	}
}
