// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Phénomènes visibles dans le monde : tornades, météores, aurores, ondes lumineuses, éclairs en chaîne. */
final class WeatherSpectacle {
	private static final class Meteor {
		double x, y, z;
		int ticks;
		PlanetWeather.Event event;
	}

	private static final class Vortex {
		double x, z, heading;
	}

	private static final int FALL = 30;
	private static final Map<Planet, List<Meteor>> METEORS = new EnumMap<>(Planet.class);
	private static final Map<Planet, Vortex> VORTICES = new EnumMap<>(Planet.class);

	private WeatherSpectacle() {
	}

	static void reset() {
		METEORS.clear();
		VORTICES.clear();
	}

	/** Particules visibles de loin. */
	private static void far(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count, double spread) {
		level.sendParticles(particle, true, false, x, y, z, count, spread, spread, spread, 0.0);
	}

	static void ring(ServerLevel level, ParticleOptions particle, double x, double y, double z, double radius, int points) {
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2.0 * i / points;
			far(level, particle, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 1, 0.1);
		}
	}

	static void tick(ServerLevel level, Planet planet, PlanetWeather.Event event, long now, RandomSource rng, float strength) {
		meteors(level, planet);
		if (event == null || level.players().isEmpty()) {
			VORTICES.remove(planet);
			return;
		}
		ServerPlayer anchor = level.players().get((int) ((now / 600L) % level.players().size()));
		boolean windy = event != PlanetWeather.Event.HEATWAVE && event != PlanetWeather.Event.ECLIPSE && !planet.airless;
		if (event.dangerous && windy && strength >= 0.6F) {
			vortex(level, planet, event, anchor, now, rng);
		} else {
			VORTICES.remove(planet);
		}
		for (ServerPlayer p : level.players()) {
			double x = p.getX() + rng.nextInt(61) - 30;
			double z = p.getZ() + rng.nextInt(61) - 30;
			double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
			switch (event) {
				case ERUPTION -> {
					if (now % 25 == 0 && strength >= 0.4F) {
						spawnMeteor(level, planet, p, event, rng);
					}
				}
				case METEOR_SHOWER -> {
					if (now % 18 == 0 && strength >= 0.4F) {
						spawnMeteor(level, planet, p, event, rng);
					}
				}
				case SANDSTORM -> {
					if (now % 5 == 0) {
						far(level, ParticleTypes.CLOUD, x, ground + 0.5, z, 10, 1.6);
						far(level, ParticleTypes.WHITE_ASH, x, ground + 3.0, z, 20, 2.5);
					}
				}
				case HEATWAVE -> {
					if (now % 10 == 0) {
						far(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, x, ground + 0.2, z, 1, 0.3);
					}
				}
				case ECLIPSE -> {
					if (now % 20 == 0) {
						ring(level, ParticleTypes.SCULK_SOUL, x, ground + 1.0, z, 3.0, 10);
					}
				}
				case STARFALL -> {
					if (now % 8 == 0) {
						// Étoile filante : une traînée oblique haut dans le ciel.
						for (int i = 0; i < 16; i++) {
							far(level, ParticleTypes.END_ROD, x + i * 0.9, ground + 30.0 + i * 0.6, z, 1, 0.05);
						}
					}
				}
				case SOLAR_FLARE -> {
					if (now % 4 == 0) {
						aurora(level, p, now);
					}
				}
				case AURORA -> {
					if (now % 4 == 0) {
						aurora(level, p, now);
					}
				}
				case GLOW_TIDE -> {
					long age = now % 40;
					if (age % 4 == 0) {
						ring(level, ParticleTypes.GLOW, p.getX(), p.getY() + 0.2, p.getZ(), 2.0 + age * 0.45, 28);
					}
				}
				case BLIZZARD -> {
					if (now % 6 == 0) {
						for (int i = 0; i < 8; i++) {
							far(level, ParticleTypes.SNOWFLAKE, x + i * 0.35, ground + i * 1.2, z, 2, 0.1);
						}
						far(level, ParticleTypes.CLOUD, x, ground + 0.3, z, 6, 0.8);
					}
				}
				case ASH_STORM -> {
					if (now % 8 == 0) {
						far(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, ground + 1.0, z, 3, 1.5);
					}
				}
				case ACID_RAIN -> {
					if (now % 3 == 0) {
						far(level, ParticleTypes.SPLASH, x, ground + 0.1, z, 12, 0.5);
						far(level, ParticleTypes.ITEM_SLIME, x, ground + 0.2, z, 3, 0.3);
					}
				}
				case SPORE_STORM -> {
					if (now % 10 == 0) {
						ring(level, ParticleTypes.SPORE_BLOSSOM_AIR, x, ground + 1.0, z, 2.5, 14);
					}
				}
				case ELECTRIC_STORM -> {
					if (now % 45 == 0) {
						arc(level, x, ground, z, rng);
					}
				}
			}
		}
	}

	/** Arc électrique en zigzag entre le ciel et le sol. */
	private static void arc(ServerLevel level, double x, double ground, double z, RandomSource rng) {
		double cx = x;
		double cz = z;
		for (int i = 40; i >= 0; i--) {
			cx += rng.nextDouble() * 1.6 - 0.8;
			cz += rng.nextDouble() * 1.6 - 0.8;
			far(level, ParticleTypes.ELECTRIC_SPARK, cx, ground + i * 0.8, cz, 3, 0.15);
		}
		level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, -1), true, false, cx, ground + 1.0, cz, 1, 0.0, 0.0, 0.0, 0.0);
		level.playSound(null, cx, ground, cz, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4.0F, 1.4F);
	}

	/** Trois rubans ondulants très haut dans le ciel. */
	private static void aurora(ServerLevel level, ServerPlayer p, long now) {
		ParticleOptions[] colors = {ParticleTypes.END_ROD, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.GLOW};
		for (int band = 0; band < 3; band++) {
			for (int i = -24; i <= 24; i += 4) {
				double wave = Math.sin(i * 0.12 + now * 0.03 + band * 2.0);
				far(level, colors[band], p.getX() + i, p.getY() + 28.0 + band * 3.0 + wave * 3.0,
					p.getZ() - 14.0 + band * 12.0 + wave * 6.0, 2, 0.4);
			}
		}
	}

	private static void spawnMeteor(ServerLevel level, Planet planet, ServerPlayer p, PlanetWeather.Event event, RandomSource rng) {
		boolean safe = PlanetWeather.protectedFrom(p, event);
		double angle = rng.nextDouble() * Math.PI * 2.0;
		double dist = (safe ? 14.0 : 5.0) + rng.nextDouble() * 20.0;
		Meteor m = new Meteor();
		m.x = Math.floor(p.getX() + Math.cos(angle) * dist) + 0.5;
		m.z = Math.floor(p.getZ() + Math.sin(angle) * dist) + 0.5;
		m.y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(m.x), (int) Math.floor(m.z));
		m.ticks = FALL;
		m.event = event;
		METEORS.computeIfAbsent(planet, k -> new ArrayList<>()).add(m);
		level.playSound(null, m.x, m.y + 20.0, m.z, SoundEvents.FIRECHARGE_USE, SoundSource.WEATHER, 3.0F, 0.5F);
	}

	private static void meteors(ServerLevel level, Planet planet) {
		List<Meteor> list = METEORS.get(planet);
		if (list == null) {
			return;
		}
		for (java.util.Iterator<Meteor> it = list.iterator(); it.hasNext(); ) {
			Meteor m = it.next();
			double k = m.ticks / (double) FALL;
			// Trajectoire oblique, bien visible avant l'impact : on a le temps de s'écarter.
			double x = m.x + k * 18.0;
			double y = m.y + k * 45.0;
			far(level, ParticleTypes.FLAME, x, y, m.z, 14, 0.35);
			far(level, ParticleTypes.LAVA, x, y, m.z, 3, 0.2);
			far(level, ParticleTypes.LARGE_SMOKE, x + 1.2, y + 2.8, m.z, 5, 0.4);
			if (m.ticks % 6 == 0) {
				ring(level, ParticleTypes.SMALL_FLAME, m.x, m.y + 0.2, m.z, 2.5, 12);
			}
			if (--m.ticks <= 0) {
				impact(level, m);
				it.remove();
			}
		}
	}

	/** Explosion sans dégâts au décor ; seul le sol naturel devient du magma. */
	private static void impact(ServerLevel level, Meteor m) {
		far(level, ParticleTypes.EXPLOSION_EMITTER, m.x, m.y + 0.5, m.z, 2, 0.5);
		level.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, -1), true, false, m.x, m.y + 1.0, m.z, 1, 0.0, 0.0, 0.0, 0.0);
		ring(level, ParticleTypes.FLAME, m.x, m.y + 0.3, m.z, 3.0, 24);
		ring(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, m.x, m.y + 0.3, m.z, 5.0, 24);
		level.explode(null, m.x, m.y + 0.5, m.z, 2.0F, Level.ExplosionInteraction.NONE);
		BlockPos ground = BlockPos.containing(m.x, m.y - 1.0, m.z);
		var soil = level.getBlockState(ground);
		if (soil.is(PlanetBlocks.PYRAX_ASH) || soil.is(PlanetBlocks.SULFUR_BLOCK) || soil.is(Blocks.BASALT)
				|| soil.is(Blocks.BLACKSTONE)) {
			level.setBlock(ground, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
			if (m.event == PlanetWeather.Event.ERUPTION && level.getBlockState(ground.above()).isAir() && level.getRandom().nextInt(2) == 0) {
				level.setBlock(ground.above(), Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
		for (ServerPlayer p : level.players()) {
			if (!PlanetWeather.protectedFrom(p, m.event) && p.distanceToSqr(m.x, m.y, m.z) < 9.0) {
				if (m.event == PlanetWeather.Event.ERUPTION) {
					p.igniteForSeconds(4.0F);
				} else {
					p.hurtServer(level, level.damageSources().magic(), 5.0F);
				}
			}
		}
	}

	/** Tornade errante : aspire et soulève les joueurs à découvert, puis les repose en douceur. */
	private static void vortex(ServerLevel level, Planet planet, PlanetWeather.Event event, ServerPlayer anchor, long now,
			RandomSource rng) {
		Vortex v = VORTICES.get(planet);
		if (v == null || anchor.distanceToSqr(v.x, anchor.getY(), v.z) > 70.0 * 70.0) {
			v = new Vortex();
			double a = rng.nextDouble() * Math.PI * 2.0;
			v.x = anchor.getX() + Math.cos(a) * 30.0;
			v.z = anchor.getZ() + Math.sin(a) * 30.0;
			v.heading = a + Math.PI;
			VORTICES.put(planet, v);
		}
		v.heading += rng.nextDouble() * 0.3 - 0.15;
		v.x += Math.cos(v.heading) * 0.12;
		v.z += Math.sin(v.heading) * 0.12;
		double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(v.x), (int) Math.floor(v.z));
		if (now % 2 == 0) {
			ParticleOptions particle = switch (event) {
				case BLIZZARD -> ParticleTypes.SNOWFLAKE;
				case SPORE_STORM, ACID_RAIN -> ParticleTypes.ITEM_SLIME;
				case ERUPTION -> ParticleTypes.FLAME;
				case ASH_STORM -> ParticleTypes.LARGE_SMOKE;
				case SANDSTORM -> ParticleTypes.CLOUD;
				default -> ParticleTypes.SPLASH;
			};
			for (int h = 0; h < 20; h++) {
				double r = 0.8 + h * h * 0.014;
				for (int arm = 0; arm < 3; arm++) {
					double a = now * 0.35 + h * 0.45 + arm * Math.PI * 2.0 / 3.0;
					far(level, particle, v.x + Math.cos(a) * r, ground + h * 1.3, v.z + Math.sin(a) * r, 2, 0.15);
				}
			}
		}
		if (now % 40 == 0) {
			level.playSound(null, v.x, ground + 4.0, v.z, SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, 2.0F, 0.4F);
		}
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator() || p.isCreative() || PlanetWeather.protectedFrom(p, event)
					|| !PlanetWeather.openSky(level, p)) {
				continue;
			}
			double dx = v.x - p.getX();
			double dz = v.z - p.getZ();
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < 7.0 && p.getY() < ground + 14.0 && now % 3 == 0) {
				double n = Math.max(d, 1.0);
				p.push((dx / n) * 0.14 - (dz / n) * 0.18, 0.2, (dz / n) * 0.14 + (dx / n) * 0.18);
				p.hurtMarked = true;
				p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, true, true));
			}
		}
	}
}
