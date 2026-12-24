// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import com.mojang.serialization.Codec;
import com.spacecraft.space.slice.SpaceSliceLevels;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Placement des planètes selon la graine du monde, et carnet des découvertes de chaque joueur (gardé avec le monde).
 * Une planète est découverte en verrouillant son signal au scanner, ou en y mettant les pieds ; elle apparaît alors au GPS.
 */
public final class PlanetDiscovery {
	private static final class Data extends SavedData {
		static final Codec<Data> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT)
			.xmap(map -> new Data(new HashMap<>(map)), data -> data.players).fieldOf("players").codec();
		static final SavedDataType<Data> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, "discoveries"), Data::new, CODEC, null);

		final Map<String, Integer> players;

		Data() {
			this(new HashMap<>());
		}

		Data(Map<String, Integer> players) {
			this.players = players;
		}
	}

	/** Depuis quel tick chaque joueur tient un scanner dans l'espace : le client n'est pas cru sur parole. */
	private static final Map<java.util.UUID, Integer> LISTENING = new HashMap<>();
	private static final int MIN_LISTEN_TICKS = 40;

	private PlanetDiscovery() {
	}

	/** À appeler avant {@code PlanetMaps.init()} : les cartes dépendent des positions. */
	static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(PlanetDiscovery::placePlanets);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
		ServerPlayNetworking.registerGlobalReceiver(PlanetDiscoverPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			Planet[] planets = Planet.values();
			Integer since = LISTENING.get(player.getUUID());
			if (payload.planet() >= 0 && payload.planet() < planets.length && listening(player) && since != null
					&& player.level().getServer().getTickCount() - since >= MIN_LISTEN_TICKS) {
				// Une découverte à la fois : la suivante demande une nouvelle écoute.
				LISTENING.remove(player.getUUID());
				discover(player, planets[payload.planet()]);
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LISTENING.clear());
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LISTENING.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 5 == 0) {
				for (ServerPlayer player : server.getPlayerList().getPlayers()) {
					if (listening(player)) {
						LISTENING.putIfAbsent(player.getUUID(), server.getTickCount());
					} else {
						LISTENING.remove(player.getUUID());
					}
				}
			}
			if (server.getTickCount() % 40 != 0) {
				return;
			}
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				Planet planet = Planet.byKey(player.level().dimension());
				if (planet != null) {
					discover(player, planet);
				}
			}
		});
	}

	private static boolean listening(ServerPlayer player) {
		return !player.isSpectator() && SpaceSliceLevels.indexOf(player.level()).isPresent() && PlanetScanner.holding(player);
	}

	private static void placePlanets(MinecraftServer server) {
		long seed = server.overworld().getSeed();
		Planet[] planets = Planet.values();
		double[][] centers = PlanetPlacement.positions(seed, planets.length);
		int[][] beacons = PlanetPlacement.beacons(seed, planets.length);
		for (int i = 0; i < planets.length; i++) {
			planets[i].place(centers[i][0], centers[i][1], centers[i][2]);
			planets[i].placeBeacon(beacons[i][0], beacons[i][1]);
		}
	}

	private static Data data(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(Data.TYPE);
	}

	private static int mask(ServerPlayer player) {
		return data(player.level().getServer()).players.getOrDefault(player.getUUID().toString(), 0);
	}

	public static boolean isDiscovered(ServerPlayer player, Planet planet) {
		return (mask(player) & 1 << planet.ordinal()) != 0;
	}

	static void discover(ServerPlayer player, Planet planet) {
		if (isDiscovered(player, planet)) {
			return;
		}
		Data data = data(player.level().getServer());
		data.players.put(player.getUUID().toString(), mask(player) | 1 << planet.ordinal());
		data.setDirty();
		player.sendSystemMessage(Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".discovered",
			Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".planet." + planet.id)));
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_LEVELUP,
			SoundSource.PLAYERS, 0.8F, 1.4F);
		sync(player);
	}

	static void sync(ServerPlayer player) {
		Planet[] planets = Planet.values();
		double[] centers = new double[planets.length * 3];
		int[] beacons = new int[planets.length * 2];
		for (int i = 0; i < planets.length; i++) {
			centers[i * 3] = planets[i].layout().centerX();
			centers[i * 3 + 1] = planets[i].layout().centerY();
			centers[i * 3 + 2] = planets[i].layout().centerZ();
			// Une balise n'est révélée qu'une fois la planète découverte : un client modifié ne peut pas la lire avant.
			if (isDiscovered(player, planets[i])) {
				beacons[i * 2] = planets[i].beaconX();
				beacons[i * 2 + 1] = planets[i].beaconZ();
			}
		}
		ServerPlayNetworking.send(player, new PlanetSyncPayload(centers, beacons, mask(player)));
	}
}
