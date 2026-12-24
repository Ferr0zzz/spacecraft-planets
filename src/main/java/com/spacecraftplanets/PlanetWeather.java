// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Météo propre à chaque planète : deux phénomènes par planète, qui se déclenchent au hasard après une période calme.
 * Les effets ne touchent que les joueurs à l'air libre (un toit suffit à s'abriter).
 * Sylvara : tempête de spores, pluie acide. Cryon : blizzard, aurore polaire.
 * Aridia : tempête de sable, canicule. Umbra : éclipse, pluie d'étoiles. Selene : pluie de météores, éruption solaire.
 * Pyrax : éruption volcanique (bombes de lave), tempête de cendres. Thalassa : orage électrique, marée lumineuse.
 */
final class PlanetWeather {
	enum Event {
		SPORE_STORM(Planet.SYLVARA, "spore_storm", true),
		ACID_RAIN(Planet.SYLVARA, "acid_rain", true),
		BLIZZARD(Planet.CRYON, "blizzard", true),
		AURORA(Planet.CRYON, "aurora", false),
		ERUPTION(Planet.PYRAX, "eruption", true),
		ASH_STORM(Planet.PYRAX, "ash_storm", true),
		ELECTRIC_STORM(Planet.THALASSA, "electric_storm", true),
		GLOW_TIDE(Planet.THALASSA, "glow_tide", false),
		SANDSTORM(Planet.ARIDIA, "sandstorm", true),
		HEATWAVE(Planet.ARIDIA, "heatwave", true),
		ECLIPSE(Planet.UMBRA, "eclipse", true),
		STARFALL(Planet.UMBRA, "starfall", false),
		METEOR_SHOWER(Planet.SELENE, "meteor_shower", true),
		SOLAR_FLARE(Planet.SELENE, "solar_flare", true);

		final Planet planet;
		final String id;
		final boolean dangerous;

		Event(Planet planet, String id, boolean dangerous) {
			this.planet = planet;
			this.id = id;
			this.dangerous = dangerous;
		}

		/** Module de protection qui annule ce phénomène (null : aucun). */
		net.minecraft.world.item.Item shield() {
			return switch (this) {
				case SPORE_STORM, ACID_RAIN -> PlanetItems.TOXIN_FILTER;
				case BLIZZARD -> PlanetItems.THERMAL_LINER;
				case ERUPTION, ASH_STORM -> PlanetItems.HEAT_SHIELD;
				case ELECTRIC_STORM -> PlanetItems.INSULATOR_CORE;
				case SANDSTORM, HEATWAVE -> PlanetItems.COOLING_VEST;
				case ECLIPSE -> PlanetItems.LUMEN_CHARM;
				case METEOR_SHOWER, SOLAR_FLARE -> PlanetItems.METEOR_PLATING;
				default -> null;
			};
		}

		/** phase : "warn", "start" ou "end". */
		Component message(String phase) {
			return Component.translatable("weather." + SpaceCraftPlanets.MOD_ID + "." + planet.id + "." + id + "." + phase);
		}
	}

	private static final int CALM_MIN = 20 * 60 * 5;
	private static final int CALM_MAX = 20 * 60 * 12;
	private static final int EVENT_MIN = 20 * 90;
	private static final int EVENT_MAX = 20 * 180;

	/** Préavis avant le début et durée de montée / descente de l'intensité (en ticks). */
	private static final int WARNING = 20 * 15;
	private static final int FADE = 20 * 10;

	private static final class State {
		Event current;
		Event next;
		long started;
		boolean titanRolled;
		long nextChange;
	}

	private static final Map<Planet, State> STATES = new EnumMap<>(Planet.class);

	private PlanetWeather() {
	}

	static void reset() {
		STATES.clear();
		WeatherSpectacle.reset();
	}

	/** Événement en cours sur une planète (null si calme). */
	static Event current(Planet planet) {
		State s = STATES.get(planet);
		return s == null ? null : s.current;
	}

	static int secondsLeft(Planet planet, long now) {
		State s = STATES.get(planet);
		return s == null ? 0 : (int) Math.max(0L, (s.nextChange - now) / 20L);
	}

	/** Déclenche une tempête dangereuse (totem), sans titan supplémentaire. */
	static void forceStorm(MinecraftServer server, Planet planet) {
		Event current = current(planet);
		if (current == null || !current.dangerous) {
			for (Event e : eventsOf(planet)) {
				if (e.dangerous) {
					force(server, planet, e);
					break;
				}
			}
		}
		STATES.computeIfAbsent(planet, k -> new State()).titanRolled = true;
	}

	/** Le module de la tempête, ou le Module universel, annule ses effets. */
	static boolean protectedFrom(ServerPlayer p, Event event) {
		net.minecraft.world.item.Item shield = event.shield();
		return shield != null && (PlanetItems.carries(p, shield) || PlanetItems.carries(p, PlanetItems.UNIVERSAL_MODULE));
	}

	/** Force un événement (commande) ; null pour arrêter. */
	static void force(MinecraftServer server, Planet planet, Event event) {
		ServerLevel level = server.getLevel(planet.levelKey);
		State s = STATES.computeIfAbsent(planet, k -> new State());
		long now = server.getTickCount();
		if (s.current != null && level != null) {
			broadcast(level, s.current.message("end"));
		}
		s.current = event;
		s.next = null;
		s.started = now;
		s.titanRolled = false;
		RandomSource rng = RandomSource.create();
		if (event != null) {
			s.nextChange = now + EVENT_MIN + rng.nextInt(EVENT_MAX - EVENT_MIN);
			if (level != null) {
				broadcast(level, event.message("start"));
			}
		} else {
			s.nextChange = now + CALM_MIN + rng.nextInt(CALM_MAX - CALM_MIN);
		}
	}

	private static float intensity(State s, long now) {
		if (s.current == null) {
			return 0.0F;
		}
		long edge = Math.min(now - s.started, s.nextChange - now);
		return Math.max(0.0F, Math.min(1.0F, edge / (float) FADE));
	}

	static void tick(MinecraftServer server) {
		long now = server.getTickCount();
		for (Planet planet : Planet.values()) {
			ServerLevel level = server.getLevel(planet.levelKey);
			if (level == null) {
				continue;
			}
			RandomSource rng = level.getRandom();
			State s = STATES.computeIfAbsent(planet, k -> {
				State n = new State();
				n.nextChange = now + CALM_MIN / 2 + rng.nextInt(CALM_MAX - CALM_MIN);
				return n;
			});
			if (level.players().isEmpty()) {
				continue;
			}
			if (s.current == null && s.next == null && now >= s.nextChange - WARNING) {
				Event[] mine = eventsOf(planet);
				s.next = mine[rng.nextInt(mine.length)];
				// Préavis complet même si l'échéance est passée pendant que la planète était vide.
				s.nextChange = Math.max(s.nextChange, now + WARNING);
				broadcast(level, s.next.message("warn"));
			}
			if (now >= s.nextChange) {
				force(server, planet, s.current == null ? s.next : null);
			}
			float strength = intensity(s, now);
			WeatherSpectacle.tick(level, planet, s.current, now, rng, strength);
			// Une chance sur trois par tempête qu'un titan surgisse, au bout de 30 secondes.
			if (s.current != null && s.current.dangerous && !s.titanRolled && now - s.started >= 600) {
				s.titanRolled = true;
				if (rng.nextInt(3) == 0) {
					PlanetTitans.summon(level, planet, level.players().get(rng.nextInt(level.players().size())));
				}
			}
			if (s.current != null) {
				ambience(level, s.current, now, rng);
				if (strength >= 0.4F) {
					apply(level, s.current, now, rng);
				}
			}
			if (now % 10 == 0) {
				PlanetWeatherPayload payload = new PlanetWeatherPayload(s.current == null ? -1 : s.current.ordinal(),
					Math.round(strength * 100.0F));
				for (ServerPlayer p : level.players()) {
					net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, payload);
				}
			}
		}
	}

	private static void sound(ServerLevel level, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, x, y, z, sound, SoundSource.WEATHER, volume, pitch);
	}

	/** Bruitages, éclairs, neige qui s'accumule et rafales. */
	private static void ambience(ServerLevel level, Event event, long now, RandomSource rng) {
		for (ServerPlayer p : level.players()) {
			double x = p.getX() + rng.nextInt(49) - 24;
			double z = p.getZ() + rng.nextInt(49) - 24;
			boolean out = !p.isSpectator() && openSky(level, p) && !protectedFrom(p, event);
			switch (event) {
				case SANDSTORM -> {
					if (now % 45 == 0) {
						sound(level, x, p.getY() + 3.0, z, SoundEvents.ELYTRA_FLYING, 0.8F, 0.5F);
					}
					if (now % 80 == 0 && out && !p.getAbilities().flying) {
						double angle = now / 900.0;
						p.push(Math.cos(angle) * 0.4, 0.05, Math.sin(angle) * 0.4);
						p.hurtMarked = true;
					}
				}
				case ECLIPSE -> {
					if (now % 120 == 0) {
						sound(level, x, p.getY(), z, SoundEvents.AMBIENT_CAVE.value(), 1.5F, 0.7F);
					}
				}
				case STARFALL -> {
					if (now % 30 == 0) {
						sound(level, x, p.getY() + 10.0, z, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.6F + rng.nextFloat());
					}
				}
				case BLIZZARD, ASH_STORM -> {
					if (now % 50 == 0) {
						sound(level, x, p.getY() + 4.0, z, SoundEvents.ELYTRA_FLYING, 0.7F, event == Event.BLIZZARD ? 0.6F : 0.45F);
					}
					if (event == Event.BLIZZARD && now % 2 == 0) {
						settleSnow(level, (int) Math.floor(p.getX()) + rng.nextInt(65) - 32, (int) Math.floor(p.getZ()) + rng.nextInt(65) - 32);
					}
					// Rafale : pousse les joueurs à découvert, dans une direction qui tourne lentement.
					if (now % 90 == 0 && out && !p.getAbilities().flying) {
						double angle = now / 1200.0;
						p.push(Math.cos(angle) * 0.35, 0.05, Math.sin(angle) * 0.35);
						p.hurtMarked = true;
					}
				}
				case ELECTRIC_STORM -> {
					if (now % 70 == 0) {
						// Éclair purement visuel : ni feu ni dégâts, le tonnerre est inclus.
						int bx = (int) Math.floor(x);
						int bz = (int) Math.floor(z);
						LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
						if (bolt != null) {
							bolt.setPos(bx + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz), bz + 0.5);
							bolt.setVisualOnly(true);
							level.addFreshEntity(bolt);
						}
					}
				}
				case ERUPTION -> {
					if (now % 100 == 0) {
						sound(level, x, p.getY(), z, SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0F, 0.35F);
					}
				}
				case ACID_RAIN -> {
					if (now % 15 == 0) {
						sound(level, x, p.getY(), z, SoundEvents.FIRE_EXTINGUISH, 0.25F, 1.6F);
					}
				}
				case AURORA -> {
					if (now % 200 == 0) {
						sound(level, p.getX(), p.getY() + 8.0, p.getZ(), SoundEvents.BEACON_ACTIVATE, 0.5F, 1.8F);
					}
				}
				default -> {
				}
			}
		}
	}

	/** Une couche de neige, uniquement sur le sol naturel (jamais sur les constructions). */
	private static void settleSnow(ServerLevel level, int x, int z) {
		BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
		var soil = level.getBlockState(pos.below());
		if (level.getBlockState(pos).isAir() && (soil.is(PlanetBlocks.CRYON_FROST) || soil.is(Blocks.SNOW_BLOCK))) {
			level.setBlock(pos, Blocks.SNOW.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	private static Event[] eventsOf(Planet planet) {
		return java.util.Arrays.stream(Event.values()).filter(e -> e.planet == planet).toArray(Event[]::new);
	}

	private static void broadcast(ServerLevel level, Component message) {
		for (ServerPlayer p : level.players()) {
			p.sendOverlayMessage(message);
		}
	}

	private static boolean exposed(ServerLevel level, ServerPlayer p) {
		return level.canSeeSky(p.blockPosition().above());
	}

	/** Aucun bloc solide au-dessus : contrairement à canSeeSky, l'eau ne compte pas comme un abri. */
	static boolean openSky(ServerLevel level, ServerPlayer p) {
		return p.getBlockY() >= level.getHeight(Heightmap.Types.OCEAN_FLOOR, p.getBlockX(), p.getBlockZ());
	}

	private static void effect(ServerPlayer p, Holder<MobEffect> eff, int ticks, int amp) {
		p.addEffect(new MobEffectInstance(eff, ticks, amp, true, true));
	}

	private static void rain(ServerLevel level, ServerPlayer p, ParticleOptions particle, int count, RandomSource rng) {
		level.sendParticles(particle, p.getX(), p.getY() + 8.0, p.getZ(), count, 10.0, 3.0, 10.0, 0.02);
	}

	private static void apply(ServerLevel level, Event event, long now, RandomSource rng) {
		boolean every5 = now % 5 == 0;
		boolean every20 = now % 20 == 0;
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator()) {
				continue;
			}
			boolean safe = protectedFrom(p, event);
			boolean out = exposed(level, p) && !safe;
			switch (event) {
				case SPORE_STORM -> {
					if (every5) {
						rain(level, p, ParticleTypes.SPORE_BLOSSOM_AIR, 14, rng);
						rain(level, p, ParticleTypes.FALLING_SPORE_BLOSSOM, 6, rng);
					}
					if (every20 && out) {
						effect(p, MobEffects.POISON, 100, 0);
						effect(p, MobEffects.NAUSEA, 120, 0);
					}
				}
				case ACID_RAIN -> {
					if (every5) {
						rain(level, p, ParticleTypes.FALLING_WATER, 16, rng);
					}
					if (now % 40 == 0 && out && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
						p.hurtServer(level, level.damageSources().magic(), 1.0F);
					}
				}
				case BLIZZARD -> {
					if (every5) {
						rain(level, p, ParticleTypes.SNOWFLAKE, 24, rng);
						level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.0, p.getZ(), 8, 6.0, 2.0, 6.0, 0.4);
					}
					if (every20 && out) {
						effect(p, MobEffects.SLOWNESS, 60, 1);
						effect(p, MobEffects.MINING_FATIGUE, 60, 0);
						p.setTicksFrozen(Math.max(p.getTicksFrozen(), p.getTicksRequiredToFreeze() + 20));
					}
				}
				case AURORA -> {
					if (every5) {
						rain(level, p, ParticleTypes.END_ROD, 3, rng);
					}
					if (every20) {
						effect(p, MobEffects.REGENERATION, 60, 0);
						effect(p, MobEffects.NIGHT_VISION, 240, 0);
					}
				}
				case ERUPTION -> {
					if (every5) {
						level.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 12.0, p.getZ(), 10, 12.0, 4.0, 12.0, 0.02);
						rain(level, p, ParticleTypes.ASH, 20, rng);
					}
				}
				case ASH_STORM -> {
					if (every5) {
						rain(level, p, ParticleTypes.WHITE_ASH, 30, rng);
						rain(level, p, ParticleTypes.ASH, 20, rng);
					}
					if (every20 && out) {
						effect(p, MobEffects.BLINDNESS, 50, 0);
						effect(p, MobEffects.SLOWNESS, 60, 0);
					}
				}
				case ELECTRIC_STORM -> {
					if (every5) {
						rain(level, p, ParticleTypes.ELECTRIC_SPARK, 10, rng);
						rain(level, p, ParticleTypes.FALLING_WATER, 12, rng);
					}
					if (now % 60 == 0 && !safe && openSky(level, p) && p.isInWater() && rng.nextInt(3) == 0) {
						level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 40, 0.6, 1.0, 0.6, 0.3);
						p.hurtServer(level, level.damageSources().lightningBolt(), 3.0F);
						effect(p, MobEffects.GLOWING, 200, 0);
					}
				}
				case SANDSTORM -> {
					if (every5) {
						rain(level, p, ParticleTypes.WHITE_ASH, 36, rng);
						level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 6, 8.0, 2.0, 8.0, 0.3);
					}
					if (every20 && out) {
						effect(p, MobEffects.SLOWNESS, 60, 0);
						effect(p, MobEffects.BLINDNESS, 50, 0);
					}
				}
				case HEATWAVE -> {
					if (every5) {
						level.sendParticles(ParticleTypes.SMALL_FLAME, p.getX(), p.getY() + 0.2, p.getZ(), 4, 8.0, 0.1, 8.0, 0.01);
					}
					// Seulement en plein jour et au soleil.
					if (every20 && out && level.isBrightOutside() && !p.isInWater()) {
						effect(p, MobEffects.HUNGER, 80, 1);
						effect(p, MobEffects.MINING_FATIGUE, 60, 0);
						if (now % 80 == 0) {
							p.hurtServer(level, level.damageSources().onFire(), 1.0F);
						}
					}
				}
				case ECLIPSE -> {
					if (every5) {
						level.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 1.0, p.getZ(), 2, 10.0, 3.0, 10.0, 0.02);
					}
					if (every20 && out) {
						effect(p, MobEffects.DARKNESS, 120, 0);
						if (now % 100 == 0 && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p.blockPosition()) < 7) {
							p.hurtServer(level, level.damageSources().magic(), 1.0F);
						}
					}
				}
				case STARFALL -> {
					if (every5) {
						rain(level, p, ParticleTypes.END_ROD, 8, rng);
					}
					if (every20) {
						effect(p, MobEffects.LUCK, 240, 1);
						effect(p, MobEffects.SLOW_FALLING, 60, 0);
					}
				}
				case METEOR_SHOWER -> {
					if (every5) {
						rain(level, p, ParticleTypes.SMALL_FLAME, 4, rng);
					}
				}
				case SOLAR_FLARE -> {
					if (every5) {
						rain(level, p, ParticleTypes.ELECTRIC_SPARK, 8, rng);
					}
					if (now % 40 == 0 && out) {
						effect(p, MobEffects.GLOWING, 60, 0);
						p.hurtServer(level, level.damageSources().magic(), 1.0F);
					}
				}
				case GLOW_TIDE -> {
					if (every5) {
						level.sendParticles(ParticleTypes.GLOW, p.getX(), p.getY() + 1.5, p.getZ(), 12, 8.0, 3.0, 8.0, 0.02);
					}
					if (every20) {
						effect(p, MobEffects.NIGHT_VISION, 240, 0);
						if (p.isInWater()) {
							effect(p, MobEffects.DOLPHINS_GRACE, 60, 0);
							effect(p, MobEffects.WATER_BREATHING, 60, 0);
						}
					}
				}
			}
		}
	}
}
