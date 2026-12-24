// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import java.util.ArrayDeque;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Après la génération vanilla d'un chunk neuf d'une planète : remplace le sol par les blocs exclusifs,
 * puis pose la flore (plantes et grandes structures végétales). Tout reste à l'intérieur du chunk.
 */
final class PlanetDecorator {
	private static final Logger LOG = LoggerFactory.getLogger(SpaceCraftPlanets.MOD_ID);
	private static final int FLAGS = Block.UPDATE_CLIENTS;
	private static final int MARGIN = 3;
	private static final int MAX_WAIT = 40;

	private record Pending(ServerLevel level, int cx, int cz, int waited) {
	}

	private static final ArrayDeque<Pending> QUEUE = new ArrayDeque<>();

	/** Réglages par biome : densité de plantes, densité de grandes structures, plante secondaire, structure spéciale. */
	private record Cfg(double plants, double big, Block plant2, double plant2Chance, String special) {
	}

	private static final Cfg DEFAULT_CFG = new Cfg(1.0, 1.0, null, 0.0, null);

	private static Cfg cfg(String path) {
		return switch (path) {
			case "sylvara_jungle" -> new Cfg(1.2, 2.0, PlanetBlocks.SPORE_POD, 0.2, null);
			case "sylvara_spore_forest" -> new Cfg(1.0, 1.6, PlanetBlocks.SPORE_POD, 0.5, "mushroom");
			case "sylvara_bloom_meadow" -> new Cfg(2.2, 0.25, PlanetBlocks.SPORE_POD, 0.3, null);
			case "sylvara_marsh" -> new Cfg(1.0, 0.6, PlanetBlocks.SPORE_POD, 0.1, null);
			case "cryon_tundra" -> new Cfg(0.8, 1.0, null, 0.0, null);
			case "cryon_glacier" -> new Cfg(0.2, 0.3, null, 0.0, null);
			case "cryon_crystal_forest" -> new Cfg(0.6, 3.0, null, 0.0, null);
			case "cryon_aurora_basin" -> new Cfg(1.6, 0.3, null, 0.0, null);
			case "pyrax_ashlands" -> new Cfg(1.0, 1.0, null, 0.0, null);
			case "pyrax_caldera" -> new Cfg(0.4, 0.5, null, 0.0, "vent");
			case "pyrax_obsidian_flats" -> new Cfg(0.15, 0.4, null, 0.0, "vent");
			case "pyrax_sulfur_fields" -> new Cfg(0.3, 0.7, null, 0.0, null);
			case "thalassa_reef" -> new Cfg(1.0, 1.0, PlanetBlocks.TIDE_LANTERN, 0.1, null);
			case "thalassa_deep" -> new Cfg(0.6, 0.6, null, 0.0, null);
			case "thalassa_kelp_forest" -> new Cfg(1.8, 0.7, PlanetBlocks.TIDE_LANTERN, 0.4, "kelp");
			case "thalassa_lagoon" -> new Cfg(1.2, 1.6, PlanetBlocks.TIDE_LANTERN, 0.25, null);
			case "aridia_dunes" -> new Cfg(0.25, 0.15, null, 0.0, null);
			case "aridia_mesa" -> new Cfg(0.4, 1.2, null, 0.0, null);
			case "aridia_salt_flats" -> new Cfg(0.05, 0.6, null, 0.0, null);
			case "umbra_hollow" -> new Cfg(1.4, 0.6, null, 0.0, null);
			case "umbra_crystal_grove" -> new Cfg(1.0, 2.4, null, 0.0, null);
			case "umbra_wastes" -> new Cfg(0.3, 0.4, null, 0.0, null);
			case "selene_highlands" -> new Cfg(0.05, 0.4, null, 0.0, null);
			case "selene_mare" -> new Cfg(0.0, 0.15, null, 0.0, null);
			case "selene_crystal_fields" -> new Cfg(0.8, 1.6, null, 0.0, null);
			default -> DEFAULT_CFG;
		};
	}

	private static String pathAt(ServerLevel level, int x, int y, int z) {
		return level.getBiome(new BlockPos(x, y, z)).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
	}

	private static boolean isTop(Planet planet, BlockState s) {
		return s.is(planet.top) || s.is(planet.floor) || s.is(PlanetBlocks.CRYO_ICE) || s.is(PlanetBlocks.SULFUR_BLOCK)
			|| s.is(Blocks.PACKED_ICE) || s.is(Blocks.BLUE_ICE) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.MUD)
			|| s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.BLACKSTONE) || s.is(Blocks.BASALT) || s.is(Blocks.OBSIDIAN)
			|| s.is(net.minecraft.tags.BlockTags.TERRACOTTA)
			|| s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CALCITE) || s.is(Blocks.SCULK)
			|| s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.TUFF) || s.is(Blocks.DEEPSLATE)
			|| s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.PRISMARINE) || s.is(Blocks.DARK_PRISMARINE) || s.is(Blocks.SANDSTONE);
	}

	static int chunksSeen;
	static int decorated;

	private PlanetDecorator() {
	}

	static void onChunkLoad(ServerLevel level, LevelChunk chunk, boolean generated) {
		if (!generated || Planet.of(level) == null) {
			return;
		}
		chunksSeen++;
		ChunkPos pos = chunk.getPos();
		QUEUE.add(new Pending(level, pos.x(), pos.z(), 0));
	}

	static void reset() {
		QUEUE.clear();
	}

	static void tick(MinecraftServer server) {
		int budget = 2;
		int n = QUEUE.size();
		for (int i = 0; i < n && budget > 0; i++) {
			Pending p = QUEUE.poll();
			if (p == null) {
				break;
			}
			LevelChunk live = p.level().getChunkSource().getChunkNow(p.cx(), p.cz());
			if (live == null) {
				if (p.waited() < MAX_WAIT) {
					QUEUE.add(new Pending(p.level(), p.cx(), p.cz(), p.waited() + 1));
				}
				continue;
			}
			budget--;
			try {
				decorate(p.level(), p.cx(), p.cz());
				decorated++;
			} catch (RuntimeException e) {
				LOG.error("Erreur de décoration en chunk [{}, {}]", p.cx(), p.cz(), e);
			}
		}
	}

	static void decorate(ServerLevel level, int cx, int cz) {
		Planet planet = Planet.of(level);
		if (planet == null) {
			return;
		}
		RandomSource rng = RandomSource.create(mix(level.getSeed(), cx, cz));
		int x0 = cx << 4;
		int z0 = cz << 4;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

		// Passe 1 : quelques blocs de Cryoglace dans la glace de surface (rare, comme avant).
		if (planet == Planet.CRYON) {
			for (int x = x0; x < x0 + 16; x++) {
				for (int z = z0; z < z0 + 16; z++) {
					sprinkleCryoIce(level, p.set(x, groundY(level, x, z), z));
				}
			}
		}

		Cfg chunkCfg = cfg(pathAt(level, x0 + 8, groundY(level, x0 + 8, z0 + 8), z0 + 8));

		// Passe 2 : plantes
		int plants = (int) ((14 + rng.nextInt(14)) * chunkCfg.plants());
		for (int i = 0; i < plants; i++) {
			int x = x0 + rng.nextInt(16);
			int z = z0 + rng.nextInt(16);
			int y = groundY(level, x, z);
			if (isGround(level, planet, p.set(x, y, z)) && isFree(level.getBlockState(p.set(x, y + 1, z)))) {
				Cfg local = cfg(pathAt(level, x, y, z));
				Block plant = local.plant2() != null && rng.nextDouble() < local.plant2Chance() ? local.plant2() : planet.plant;
				level.setBlock(p.set(x, y + 1, z), plant.defaultBlockState(), FLAGS);
			}
		}

		// Passe minerais et ruines
		ores(level, planet, rng, x0, z0);
		if (rng.nextInt(28) == 0) {
			ruin(level, planet, rng, x0 + 4 + rng.nextInt(8), z0 + 4 + rng.nextInt(8));
		}

		// Monument propre à la planète, rare et visible de loin.
		if (rng.nextInt(14) == 0) {
			landmark(level, planet, rng, x0 + 7, z0 + 7);
		}

		// Passe 3 : grandes structures végétales
		int big = (int) Math.ceil((2 + rng.nextInt(5)) * chunkCfg.big());
		for (int i = 0; i < big; i++) {
			int x = x0 + MARGIN + rng.nextInt(16 - 2 * MARGIN);
			int z = z0 + MARGIN + rng.nextInt(16 - 2 * MARGIN);
			int y = groundY(level, x, z);
			if (!isGround(level, planet, p.set(x, y, z))) {
				continue;
			}
			boolean submerged = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1 > y;
			if (submerged && planet.style != Planet.Style.CORAL) {
				continue;
			}
			if (planet.style == Planet.Style.CORAL && !submerged && rng.nextInt(3) != 0) {
				continue;
			}
			String special = cfg(pathAt(level, x, y, z)).special();
			if ("mushroom".equals(special)) {
				mushroom(level, rng, x, y + 1, z);
				continue;
			}
			if ("vent".equals(special)) {
				vent(level, rng, x, y, z);
				continue;
			}
			if ("kelp".equals(special) && submerged && rng.nextInt(2) == 0) {
				kelp(level, planet, rng, x, y + 1, z);
				continue;
			}
			switch (planet.style) {
				case JUNGLE -> jungleTree(level, planet, rng, x, y + 1, z);
				case SPIRE -> spire(level, planet, rng, x, y + 1, z);
				case PYLON -> pylon(level, planet, rng, x, y + 1, z);
				case CORAL -> coral(level, planet, rng, x, y + 1, z);
				case DUNE -> hoodoo(level, planet, rng, x, y + 1, z);
				case VOID -> shards(level, planet, rng, x, y + 1, z);
				case CRATER -> boulder(level, planet, rng, x, y, z);
			}
		}

		// En dernier : rien ne doit pousser dans la balise.
		if (x0 == (planet.beaconX() >> 4) << 4 && z0 == (planet.beaconZ() >> 4) << 4) {
			beacon(level, planet, rng);
		}
	}

	// ------------------------------------------------------------------ sol

	private static int groundY(ServerLevel level, int x, int z) {
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
	}

	private static boolean isGround(ServerLevel level, Planet planet, BlockPos pos) {
		return isTop(planet, level.getBlockState(pos));
	}

	private static boolean isFree(BlockState s) {
		return s.isAir() || s.is(Blocks.WATER);
	}

	private static void sprinkleCryoIce(ServerLevel level, BlockPos pos) {
		int h = (pos.getX() * 73856093) ^ (pos.getZ() * 19349663);
		h = (h ^ (h >>> 13)) & 0xFFFF;
		String biome = pathAt(level, pos.getX(), pos.getY(), pos.getZ());
		int rarity = "cryon_glacier".equals(biome) ? 16 : "cryon_crystal_forest".equals(biome) ? 120 : 0;
		if (rarity > 0 && h % rarity == 0 && (level.getBlockState(pos).is(Blocks.PACKED_ICE)
				|| level.getBlockState(pos).is(PlanetBlocks.CRYON_FROST))) {
			level.setBlock(pos, PlanetBlocks.CRYO_ICE.defaultBlockState(), FLAGS);
		}
	}

	// ------------------------------------------------------------------ structures

	private static void put(ServerLevel level, int x, int y, int z, BlockState state) {
		BlockPos pos = new BlockPos(x, y, z);
		if (y < level.getMinY() || y >= level.getMaxY()) {
			return;
		}
		BlockState cur = level.getBlockState(pos);
		if (isFree(cur) || cur.is(PlanetBlocks.SYLVARA_LEAVES) || cur.getBlock() == PlanetBlocks.SYLVARA_FERN
			|| cur.getBlock() == PlanetBlocks.FROST_BLOOM || cur.getBlock() == PlanetBlocks.MAGMA_BLOOM
			|| cur.getBlock() == PlanetBlocks.GLOW_ANEMONE) {
			level.setBlock(pos, state, FLAGS);
		}
	}

	private static void jungleTree(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		int h = 5 + rng.nextInt(5);
		BlockState log = pl.structA.defaultBlockState();
		BlockState leaf = pl.structB.defaultBlockState();
		for (int dy = h - 3; dy <= h + 1; dy++) {
			int r = dy >= h ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz <= r * r + 1 && !(dx == 0 && dz == 0 && dy <= h)) {
						put(level, x + dx, y + dy, z + dz, leaf);
					}
				}
			}
		}
		for (int dy = 0; dy <= h; dy++) {
			put(level, x, y + dy, z, log);
		}
	}

	private static void spire(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		int h = 4 + rng.nextInt(8);
		BlockState body = pl.structA.defaultBlockState();
		BlockState glow = pl.structB.defaultBlockState();
		for (int dy = 0; dy < h; dy++) {
			put(level, x, y + dy, z, body);
			if (dy >= 1 && dy < h - 2 && rng.nextInt(3) == 0) {
				int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
				int[] d = dirs[rng.nextInt(4)];
				put(level, x + d[0], y + dy, z + d[1], body);
				if (rng.nextInt(3) == 0) {
					put(level, x + d[0], y + dy + 1, z + d[1], body);
				}
			}
		}
		put(level, x, y + h, z, glow);
	}

	private static void pylon(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		int h = 3 + rng.nextInt(5);
		BlockState body = pl.structA.defaultBlockState();
		BlockState glow = pl.structB.defaultBlockState();
		for (int dy = 0; dy < h; dy++) {
			put(level, x, y + dy, z, body);
		}
		put(level, x, y + h, z, glow);
		if (rng.nextInt(2) == 0) {
			put(level, x + 1, y + h - 1, z, glow);
			put(level, x - 1, y + h - 1, z, glow);
			put(level, x, y + h - 1, z + 1, glow);
			put(level, x, y + h - 1, z - 1, glow);
		}
	}

	private static void coral(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		BlockState body = pl.structA.defaultBlockState();
		BlockState glow = pl.structB.defaultBlockState();
		int cx = x;
		int cy = y;
		int cz = z;
		int steps = 6 + rng.nextInt(6);
		for (int i = 0; i < steps; i++) {
			put(level, cx, cy, cz, i == steps - 1 || rng.nextInt(5) == 0 ? glow : body);
			switch (rng.nextInt(4)) {
				case 0 -> cx = Math.min(Math.max(cx + 1, x - 2), x + 2);
				case 1 -> cx = Math.min(Math.max(cx - 1, x - 2), x + 2);
				case 2 -> cz = Math.min(Math.max(cz + 1, z - 2), z + 2);
				default -> cy++;
			}
		}
	}

	/** Aridia : cheminée de fée, une colonne de roche coiffée d'un bloc plus large. */
	private static void hoodoo(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		int h = 3 + rng.nextInt(6);
		BlockState rock = pl.structA.defaultBlockState();
		for (int dy = 0; dy < h; dy++) {
			put(level, x, y + dy, z, dy % 3 == 1 ? Blocks.TERRACOTTA.defaultBlockState() : rock);
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				put(level, x + dx, y + h, z + dz, rock);
			}
		}
		if (rng.nextInt(4) == 0) {
			put(level, x, y + h + 1, z, pl.structB.defaultBlockState());
		}
	}

	/** Umbra : gerbe d'éclats de cristal inclinés. */
	private static void shards(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		BlockState body = pl.structA.defaultBlockState();
		BlockState glow = pl.structB.defaultBlockState();
		int count = 2 + rng.nextInt(3);
		for (int i = 0; i < count; i++) {
			int sx = rng.nextInt(3) - 1;
			int sz = rng.nextInt(3) - 1;
			int h = 3 + rng.nextInt(5);
			for (int dy = 0; dy < h; dy++) {
				int lean = dy / 3;
				put(level, x + sx * lean, y + dy, z + sz * lean, dy == h - 1 ? glow : body);
			}
		}
	}

	/** Selene : rocher à demi enfoui, parfois hérissé d'un cristal d'hélium. */
	private static void boulder(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		int r = 1 + rng.nextInt(2);
		BlockState rock = pl.structA.defaultBlockState();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dy = 0; dy <= r; dy++) {
					if (dx * dx + dz * dz + dy * dy <= r * r + rng.nextInt(2)) {
						put(level, x + dx, y + 1 + dy, z + dz, rock);
					}
				}
			}
		}
		if (cfg(pathAt(level, x, y, z)).big() > 1.0) {
			for (int dy = 0; dy < 3 + rng.nextInt(4); dy++) {
				put(level, x, y + r + 1 + dy, z, pl.structB.defaultBlockState());
			}
		}
	}

	private static Block oreOf(Planet planet) {
		return switch (planet) {
			case SYLVARA -> PlanetBlocks.SYLVARA_ORE;
			case CRYON -> PlanetBlocks.CRYON_ORE;
			case PYRAX -> PlanetBlocks.PYRAX_ORE;
			case THALASSA -> PlanetBlocks.THALASSA_ORE;
			case ARIDIA -> PlanetBlocks.ARIDIA_ORE;
			case UMBRA -> PlanetBlocks.UMBRA_ORE;
			case SELENE -> PlanetBlocks.SELENE_ORE;
		};
	}

	/** Petits filons du minerai de la planète sous la surface. */
	private static void ores(ServerLevel level, Planet planet, RandomSource rng, int x0, int z0) {
		BlockState ore = oreOf(planet).defaultBlockState();
		for (int v = 0; v < 6; v++) {
			int x = x0 + 1 + rng.nextInt(14);
			int z = z0 + 1 + rng.nextInt(14);
			int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 6;
			if (top <= level.getMinY() + 10) {
				continue;
			}
			int y = level.getMinY() + 8 + rng.nextInt(top - level.getMinY() - 8);
			for (int i = 0; i < 4 + rng.nextInt(4); i++) {
				BlockPos pos = new BlockPos(x + rng.nextInt(3) - 1, y + rng.nextInt(3) - 1, z + rng.nextInt(3) - 1);
				BlockState cur = level.getBlockState(pos);
				if (cur.is(Blocks.STONE) || cur.is(Blocks.DEEPSLATE) || cur.is(Blocks.ANDESITE) || cur.is(Blocks.GRANITE)
					|| cur.is(Blocks.DIORITE) || cur.is(Blocks.TUFF)) {
					level.setBlock(pos, ore, FLAGS);
				}
			}
		}
	}

	private static Block bricks(Planet planet) {
		return switch (planet) {
			case SYLVARA -> PlanetBlocks.SYLVARA_BRICKS;
			case CRYON -> PlanetBlocks.CRYON_BRICKS;
			case PYRAX -> PlanetBlocks.PYRAX_BRICKS;
			case THALASSA -> PlanetBlocks.THALASSA_BRICKS;
			case ARIDIA -> PlanetBlocks.ARIDIA_BRICKS;
			case UMBRA -> PlanetBlocks.UMBRA_BRICKS;
			case SELENE -> PlanetBlocks.SELENE_BRICKS;
		};
	}

	private static Block lamp(Planet planet) {
		return switch (planet) {
			case SYLVARA -> PlanetBlocks.SYLVARA_LAMP;
			case CRYON -> PlanetBlocks.CRYON_LAMP;
			case PYRAX -> PlanetBlocks.PYRAX_LAMP;
			case THALASSA -> PlanetBlocks.THALASSA_LAMP;
			case ARIDIA -> PlanetBlocks.ARIDIA_LAMP;
			case UMBRA -> PlanetBlocks.UMBRA_LAMP;
			case SELENE -> PlanetBlocks.SELENE_LAMP;
		};
	}

	/**
	 * La balise ancienne : une seule par planète, à la position que capte le scanner. Une plateforme, quatre piliers, un
	 * mât surmonté d'une lampe et un coffre contenant un fragment de signal. Elle tient dans un chunk.
	 */
	private static void beacon(ServerLevel level, Planet planet, RandomSource rng) {
		int cx = planet.beaconX();
		int cz = planet.beaconZ();
		// Sur l'eau ou la lave, la plateforme flotte à la surface.
		int y = Math.max(level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz) - 1, level.getSeaLevel() - 1);
		y = Math.min(y, level.getMaxY() - 16);
		BlockState floor = bricks(planet).defaultBlockState();
		BlockState wall = planet.structA.defaultBlockState();
		for (int dx = -5; dx <= 5; dx++) {
			for (int dz = -5; dz <= 5; dz++) {
				if (dx * dx + dz * dz > 29) {
					continue;
				}
				level.setBlock(new BlockPos(cx + dx, y, cz + dz), floor, FLAGS);
				level.setBlock(new BlockPos(cx + dx, y - 1, cz + dz), floor, FLAGS);
				for (int dy = 1; dy <= 6; dy++) {
					level.setBlock(new BlockPos(cx + dx, y + dy, cz + dz), Blocks.AIR.defaultBlockState(), FLAGS);
				}
			}
		}
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				for (int dy = 1; dy <= 4; dy++) {
					level.setBlock(new BlockPos(cx + 3 * sx, y + dy, cz + 3 * sz), wall, FLAGS);
				}
				level.setBlock(new BlockPos(cx + 3 * sx, y + 5, cz + 3 * sz), lamp(planet).defaultBlockState(), FLAGS);
			}
		}
		for (int dy = 1; dy <= 12; dy++) {
			level.setBlock(new BlockPos(cx, y + dy, cz), dy % 4 == 0 ? planet.structB.defaultBlockState() : wall, FLAGS);
		}
		level.setBlock(new BlockPos(cx, y + 13, cz), lamp(planet).defaultBlockState(), FLAGS);
		chest(level, rng, new BlockPos(cx, y + 1, cz + 2), "chests/" + planet.id + "_beacon");
	}

	private static void chest(ServerLevel level, RandomSource rng, BlockPos pos, String table) {
		level.setBlock(pos, Blocks.CHEST.defaultBlockState(), FLAGS);
		net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, rng, pos,
			net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
				net.minecraft.resources.Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, table)));
	}

	/** Ruine thématique de 7x7 avec un coffre de butin (ressources et modules de la planète). */
	private static void ruin(ServerLevel level, Planet planet, RandomSource rng, int cx, int cz) {
		int y = groundY(level, cx, cz);
		if (!isGround(level, planet, new BlockPos(cx, y, cz))) {
			return;
		}
		boolean submerged = level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz) - 1 > y;
		if (submerged && planet.style != Planet.Style.CORAL) {
			return;
		}
		BlockState floor = bricks(planet).defaultBlockState();
		BlockState wall = planet.structA.defaultBlockState();
		BlockState glow = planet.structB.defaultBlockState();
		int waterTop = level.getHeight(Heightmap.Types.WORLD_SURFACE, cx, cz) - 1;
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				int x = cx + dx;
				int z = cz + dz;
				level.setBlock(new BlockPos(x, y, z), floor, FLAGS);
				boolean edge = Math.abs(dx) == 3 || Math.abs(dz) == 3;
				boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
				for (int dy = 1; dy <= 4; dy++) {
					BlockPos pos = new BlockPos(x, y + dy, z);
					if (corner && dy <= 4) {
						level.setBlock(pos, dy == 4 ? glow : wall, FLAGS);
					} else if (edge && dy <= 3 && rng.nextInt(10) < 6 && !(dx == 0 || dz == 0)) {
						level.setBlock(pos, wall, FLAGS);
					} else if ((!edge || dx == 0 || dz == 0) && dy <= 3) {
						Block fill = y + dy <= waterTop ? Blocks.WATER : Blocks.AIR;
						level.setBlock(pos, fill.defaultBlockState(), FLAGS);
					}
				}
			}
		}
		chest(level, rng, new BlockPos(cx, y + 1, cz), "chests/" + planet.id + "_ruin");
	}

	/** Champignon géant de Sylvara : pied blanc, chapeau de feuillage violet lumineux. */
	private static void mushroom(ServerLevel level, RandomSource rng, int x, int y, int z) {
		int h = 4 + rng.nextInt(4);
		BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
		BlockState cap = PlanetBlocks.SYLVARA_LEAVES.defaultBlockState();
		for (int dy = 0; dy < h; dy++) {
			put(level, x, y + dy, z, stem);
		}
		int r = 2 + rng.nextInt(2);
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				if (dx * dx + dz * dz <= r * r + 1) {
					put(level, x + dx, y + h, z + dz, cap);
					if (dx * dx + dz * dz <= 2) {
						put(level, x + dx, y + h + 1, z + dz, cap);
					}
				}
			}
		}
	}

	/** Évent volcanique : colonne de magma terminée par de la lave, entourée de pierre de braise. */
	private static void vent(ServerLevel level, RandomSource rng, int x, int y, int z) {
		int h = 2 + rng.nextInt(3);
		for (int dy = 1; dy <= h; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (dx != 0 || dz != 0) {
						put(level, x + dx, y + dy, z + dz, dy == h ? PlanetBlocks.EMBER_STONE.defaultBlockState() : Blocks.BASALT.defaultBlockState());
					}
				}
			}
		}
		for (int dy = 0; dy <= h; dy++) {
			BlockPos pos = new BlockPos(x, y + dy, z);
			if (y + dy < level.getMaxY()) {
				level.setBlock(pos, dy == h ? Blocks.LAVA.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState(), FLAGS);
			}
		}
	}

	/** Longue tige sous-marine de corail, terminée par une lanterne des marées. */
	private static void kelp(ServerLevel level, Planet pl, RandomSource rng, int x, int y, int z) {
		int h = 5 + rng.nextInt(8);
		for (int dy = 0; dy < h; dy++) {
			put(level, x, y + dy, z, pl.structA.defaultBlockState());
		}
		put(level, x, y + h, z, PlanetBlocks.TIDE_LANTERN.defaultBlockState());
	}

	/**
	 * Sylvara : arbre titan ; Cryon : aiguille de glace ; Pyrax : orgues de basalte ; Thalassa : arche de corail ;
	 * Aridia : obélisque ; Umbra : cristal en lévitation ; Selene : atterrisseur écrasé.
	 */
	private static void landmark(ServerLevel level, Planet planet, RandomSource rng, int x, int z) {
		int y = groundY(level, x, z);
		if (!isGround(level, planet, new BlockPos(x, y, z))) {
			return;
		}
		BlockState a = planet.structA.defaultBlockState();
		BlockState b = planet.structB.defaultBlockState();
		switch (planet) {
			case SYLVARA -> {
				int h = 18 + rng.nextInt(9);
				for (int dx = -6; dx <= 7; dx++) {
					for (int dz = -6; dz <= 7; dz++) {
						for (int dy = -3; dy <= 3; dy++) {
							if ((dx - 0.5) * (dx - 0.5) + (dz - 0.5) * (dz - 0.5) + dy * dy * 4 <= 40) {
								put(level, x + dx, y + h + dy, z + dz, b);
							}
						}
					}
				}
				for (int dy = -2; dy <= h; dy++) {
					for (int dx = 0; dx <= 1; dx++) {
						for (int dz = 0; dz <= 1; dz++) {
							level.setBlock(new BlockPos(x + dx, y + dy, z + dz), a, FLAGS);
						}
					}
				}
			}
			case CRYON -> {
				int h = 18 + rng.nextInt(14);
				for (int dy = -2; dy <= h; dy++) {
					int r = Math.min(4, 1 + (h - dy) * 4 / h);
					for (int dx = -r; dx <= r; dx++) {
						for (int dz = -r; dz <= r; dz++) {
							if (dx * dx + dz * dz < r * r) {
								put(level, x + dx, y + dy, z + dz, (dy % 7 == 0 ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState());
							}
						}
					}
				}
				put(level, x, y + h + 1, z, b);
			}
			case PYRAX -> {
				for (int dx = -5; dx <= 5; dx++) {
					for (int dz = -5; dz <= 5; dz++) {
						int d = dx * dx + dz * dz;
						if (d > 27 || rng.nextInt(5) == 0) {
							continue;
						}
						int h = Math.max(1, 14 - d / 2 + rng.nextInt(4));
						for (int dy = -3; dy <= h; dy++) {
							put(level, x + dx, y + dy, z + dz, a);
						}
						if (rng.nextInt(9) == 0) {
							put(level, x + dx, y + h + 1, z + dz, b);
						}
					}
				}
			}
			case THALASSA -> {
				for (int i = 0; i <= 40; i++) {
					double t = Math.PI * i / 40.0;
					int dx = (int) Math.round(Math.cos(t) * 6.0);
					int dy = (int) Math.round(Math.sin(t) * 11.0);
					BlockState state = i % 7 == 3 ? b : a;
					for (int w = 0; w <= 1; w++) {
						put(level, x + dx, y + dy, z + w, state);
						put(level, x + dx, y + dy - 1, z + w, state);
					}
				}
			}
			case ARIDIA -> {
				int h = 14 + rng.nextInt(8);
				for (int dy = -2; dy <= h; dy++) {
					int r = dy > h - 3 ? 0 : 1;
					for (int dx = -r; dx <= r; dx++) {
						for (int dz = -r; dz <= r; dz++) {
							put(level, x + dx, y + dy, z + dz, Blocks.CHISELED_SANDSTONE.defaultBlockState());
						}
					}
				}
				put(level, x, y + h + 1, z, b);
			}
			case UMBRA -> {
				// Octaèdre flottant au-dessus du sol.
				int cy = y + 16 + rng.nextInt(10);
				for (int dy = -7; dy <= 7; dy++) {
					int r = 4 - Math.abs(dy) / 2;
					for (int dx = -r; dx <= r; dx++) {
						for (int dz = -r; dz <= r; dz++) {
							if (Math.abs(dx) + Math.abs(dz) <= r) {
								put(level, x + dx, cy + dy, z + dz, dx == 0 && dz == 0 ? b : a);
							}
						}
					}
				}
			}
			case SELENE -> {
				BlockState hull = Blocks.IRON_BLOCK.defaultBlockState();
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (Math.abs(dx) + Math.abs(dz) <= 3) {
							put(level, x + dx, y + 3, z + dz, hull);
							if (rng.nextInt(3) != 0) {
								put(level, x + dx, y + 4, z + dz, Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.LIGHT_GRAY).defaultBlockState());
							}
						}
					}
				}
				for (int sx = -1; sx <= 1; sx += 2) {
					for (int sz = -1; sz <= 1; sz += 2) {
						for (int k = 0; k < 3; k++) {
							put(level, x + sx * (4 - k), y + 1 + k, z + sz * (4 - k), Blocks.IRON_BARS.defaultBlockState());
						}
					}
				}
				chest(level, rng, new BlockPos(x, y + 5, z), "chests/selene_ruin");
			}
		}
	}

	private static long mix(long seed, int cx, int cz) {
		long h = seed ^ (cx * 341873128712L) ^ (cz * 132897987541L) ^ 0x5DEECE66DL;
		h ^= h >>> 33;
		h *= 0xFF51AFD7ED558CCDL;
		h ^= h >>> 33;
		return h;
	}
}
