// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import com.spacecraft.space.earth.EarthFace;
import com.spacecraft.space.earth.EarthMapFormat;
import com.spacecraft.space.earth.EarthMapSampler;
import com.spacecraft.space.earth.EarthMapping;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Calcule la "photo" de chaque planète depuis la graine du monde (même échantillonnage que la carte de la Terre,
 * sur les 6 faces du cube) et l'envoie aux joueurs. Seuls les indices de biomes partent sur le réseau,
 * le client ajoute les nuances.
 */
final class PlanetMaps {
	private static final Logger LOG = LoggerFactory.getLogger(SpaceCraftPlanets.MOD_ID);
	private static final PlanetMapPayload[] READY = new PlanetMapPayload[Planet.values().length];

	private PlanetMaps() {
	}

	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(PlanetMaps::start);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> java.util.Arrays.fill(READY, null));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendAll(handler.player));
	}

	private static int colorOf(String biomePath) {
		return switch (biomePath) {
			case "sylvara_jungle" -> 0xFF2E8B3A;
			case "sylvara_marsh" -> 0xFF6A3F8C;
			case "cryon_tundra" -> 0xFFDFF0FF;
			case "cryon_glacier" -> 0xFF8FC4FF;
			case "pyrax_ashlands" -> 0xFF5A4A42;
			case "pyrax_caldera" -> 0xFFC04A20;
			case "thalassa_reef" -> 0xFF3FD0A8;
			case "thalassa_deep" -> 0xFF0F6FA8;
			case "sylvara_spore_forest" -> 0xFF8F6FD0;
			case "sylvara_bloom_meadow" -> 0xFFA0D850;
			case "cryon_crystal_forest" -> 0xFFB8D8FF;
			case "cryon_aurora_basin" -> 0xFFC8F0E8;
			case "pyrax_obsidian_flats" -> 0xFF2E2A36;
			case "pyrax_sulfur_fields" -> 0xFFB8A030;
			case "thalassa_kelp_forest" -> 0xFF30C070;
			case "thalassa_lagoon" -> 0xFF60F0E0;
			case "aridia_dunes" -> 0xFFE0A850;
			case "aridia_mesa" -> 0xFFB05830;
			case "aridia_salt_flats" -> 0xFFF0E8D8;
			case "umbra_hollow" -> 0xFF2A2040;
			case "umbra_crystal_grove" -> 0xFF6A40B0;
			case "umbra_wastes" -> 0xFF181820;
			case "selene_highlands" -> 0xFFB8B8B8;
			case "selene_mare" -> 0xFF5C5C66;
			case "selene_crystal_fields" -> 0xFF9AB8C8;
			default -> 0xFF808080;
		};
	}

	private static void start(MinecraftServer server) {
		for (Planet planet : Planet.values()) {
			ServerLevel level = server.getLevel(planet.levelKey);
			if (level == null) {
				LOG.warn("Dimension de planète introuvable : {}", planet.id);
				continue;
			}
			EarthMapSampler sampler = EarthMapSampler.of(level, planet.layout());
			ChunkGenerator generator = level.getChunkSource().getGenerator();
			RandomState random = level.getChunkSource().randomState();
			CompletableFuture.supplyAsync(() -> compute(planet, sampler, generator, random, level), Util.backgroundExecutor())
				.whenComplete((payload, error) -> {
					if (error != null) {
						LOG.error("Carte de {} impossible à calculer", planet.id, error);
						return;
					}
					server.execute(() -> {
						READY[planet.ordinal()] = payload;
						for (ServerPlayer player : server.getPlayerList().getPlayers()) {
							ServerPlayNetworking.send(player, payload);
						}
						LOG.info("Carte de {} prête ({} octets)", planet.id, payload.compressed().length);
					});
				});
		}
	}

	/** Un texel sur STEP évalue le relief (coûteux) ; les voisins reprennent la même altitude. */
	private static final int STEP = 4;

	private static PlanetMapPayload compute(Planet planet, EarthMapSampler sampler, ChunkGenerator generator, RandomState random,
			ServerLevel level) {
		java.util.List<Integer> colors = new java.util.ArrayList<>();
		byte[] raw = new byte[EarthMapFormat.RAW_SIZE];
		int sea = generator.getSeaLevel();
		for (EarthFace face : EarthFace.values()) {
			int n = EarthMapFormat.resolution(face);
			int offset = EarthMapFormat.offset(face);
			int[] heights = new int[n];
			for (int j = 0; j < n; j++) {
				for (int i = 0; i < n; i++) {
					EarthMapping.OverworldPoint point = EarthMapFormat.texelToOverworld(planet.layout(), face, i, j);
					if (i % STEP == 0 && j % STEP == 0) {
						heights[i] = generator.getBaseHeight((int) Math.floor(point.x()), (int) Math.floor(point.z()),
							Heightmap.Types.OCEAN_FLOOR_WG, level, random);
					}
					int height = heights[i - i % STEP];
					Holder<Biome> biome = sampler.biomeAt(point);
					String path = biome.unwrapKey().map(k -> k.identifier().getPath()).orElse("?");
					int color = shade(planet, colorOf(path), height, sea);
					int index = colors.indexOf(color);
					if (index < 0 && colors.size() < 256) {
						colors.add(color);
						index = colors.size() - 1;
					}
					raw[offset + j * n + i] = (byte) Math.max(index, 0);
				}
			}
		}
		int[] palette = colors.stream().mapToInt(Integer::intValue).toArray();
		return new PlanetMapPayload(planet.ordinal(), palette, EarthMapFormat.compress(raw));
	}

	/** Mers et lacs, puis trois paliers d'altitude, pour que la photo corresponde au terrain. */
	private static int shade(Planet planet, int biomeColor, int height, int sea) {
		if (height < sea) {
			boolean deep = height < sea - 30;
			return switch (planet) {
				case SYLVARA -> 0xFF2F6E55;
				case CRYON -> 0xFF1C3F6E;
				case PYRAX -> deep ? 0xFFE0500A : 0xFFFF7A18;
				case THALASSA -> deep ? 0xFF062A55 : 0xFF0F6FA8;
				case ARIDIA, UMBRA, SELENE -> biomeColor;
			};
		}
		return switch (planet) {
			case SYLVARA -> height > 105 ? scale(biomeColor, 1.25) : height > 82 ? biomeColor : scale(biomeColor, 0.75);
			case CRYON -> height > 120 ? 0xFFFFFFFF : height < 62 ? 0xFF3A5A8A : height > 82 ? scale(biomeColor, 1.1) : biomeColor;
			case PYRAX -> height > 122 && height < 130 ? 0xFFFFB020 : height > 96 ? 0xFF241C1C : biomeColor;
			case THALASSA -> 0xFFE8DCA0;
			case ARIDIA -> height < 56 ? 0xFF6A2E18 : height > 100 ? scale(biomeColor, 0.7) : height > 78 ? scale(biomeColor, 1.15) : biomeColor;
			// Les îles flottantes ressortent en clair sur le sol sombre.
			case UMBRA -> height > 120 ? 0xFF9C7CE0 : biomeColor;
			case SELENE -> height < 56 ? scale(biomeColor, 0.6) : height > 80 ? scale(biomeColor, 1.25) : biomeColor;
		};
	}

	private static int scale(int argb, double k) {
		int r = Math.min(255, (int) (((argb >> 16) & 255) * k));
		int g = Math.min(255, (int) (((argb >> 8) & 255) * k));
		int b = Math.min(255, (int) ((argb & 255) * k));
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	private static void sendAll(ServerPlayer player) {
		for (PlanetMapPayload payload : READY) {
			if (payload != null) {
				ServerPlayNetworking.send(player, payload);
			}
		}
	}
}
