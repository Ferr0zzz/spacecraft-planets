// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Les sept titans : des créatures géantes qui surgissent pendant les tempêtes (ou avec le Totem des tempêtes),
 * chacune avec une attaque de zone toutes les 6 secondes. Elles lâchent le cœur utile au Module universel.
 */
final class PlanetTitans {
	private static final int ABILITY_PERIOD = 120;
	private static final double ABILITY_RANGE = 12.0;

	/** Titans vivants au plus par planète : ils ne disparaissent pas seuls, il faut borner leur accumulation. */
	private static final int MAX_TITANS = 3;

	private PlanetTitans() {
	}

	private static EntityType<? extends Mob> typeOf(Planet planet) {
		return switch (planet) {
			case SYLVARA -> Fauna.SPORE_MATRIARCH;
			case CRYON -> Fauna.FROST_SOVEREIGN;
			case PYRAX -> Fauna.MAGMA_COLOSSUS;
			case THALASSA -> Fauna.ABYSS_LEVIATHAN;
			case ARIDIA -> Fauna.SCORPION_EMPEROR;
			case UMBRA -> Fauna.SHADOW_DEVOURER;
			case SELENE -> Fauna.REGOLITH_COLOSSUS;
		};
	}

	private static java.util.List<? extends Mob> near(ServerLevel level, ServerPlayer p, Planet planet, double range) {
		EntityType<?> type = typeOf(planet);
		return level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(range), m -> m.getType() == type && m.isAlive());
	}

	/** Fait surgir le titan près du joueur. Faux si c'est impossible (paisible, titan déjà là, pas d'eau...). */
	static boolean summon(ServerLevel level, Planet planet, ServerPlayer p) {
		if (level.getDifficulty() == Difficulty.PEACEFUL || !near(level, p, planet, 96.0).isEmpty()
				|| level.getEntities(typeOf(planet), titan -> titan.isAlive()).size() >= MAX_TITANS) {
			return false;
		}
		RandomSource rng = level.getRandom();
		for (int attempt = 0; attempt < 32; attempt++) {
			double angle = rng.nextDouble() * Math.PI * 2.0;
			double dist = 14.0 + rng.nextDouble() * 14.0;
			int x = (int) Math.floor(p.getX() + Math.cos(angle) * dist);
			int z = (int) Math.floor(p.getZ() + Math.sin(angle) * dist);
			int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
			if (planet == Planet.THALASSA) {
				if (!level.getFluidState(new BlockPos(x, y - 1, z)).is(FluidTags.WATER)) {
					continue;
				}
				y -= 4;
			} else if (planet == Planet.CRYON || planet == Planet.UMBRA) {
				y += 14;
			}
			Mob titan = typeOf(planet).create(level, EntitySpawnReason.TRIGGERED);
			if (titan == null) {
				return false;
			}
			titan.setPos(x + 0.5, y, z + 0.5);
			titan.setPersistenceRequired();
			level.addFreshEntity(titan);
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, false, x + 0.5, y + 1.0, z + 0.5, 4, 1.5, 1.0, 1.5, 0.0);
			level.playSound(null, x, y, z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 8.0F, 0.5F);
			for (ServerPlayer other : level.players()) {
				other.sendSystemMessage(Component.translatable("message." + SpaceCraftPlanets.MOD_ID + ".titan." + planet.id));
			}
			return true;
		}
		return false;
	}

	static void tick(MinecraftServer server) {
		int now = server.getTickCount();
		if (now % ABILITY_PERIOD != 0) {
			return;
		}
		for (Planet planet : Planet.values()) {
			ServerLevel level = server.getLevel(planet.levelKey);
			if (level == null) {
				continue;
			}
			java.util.Set<Mob> titans = new java.util.HashSet<>();
			for (ServerPlayer p : level.players()) {
				titans.addAll(near(level, p, planet, 48.0));
			}
			for (Mob titan : titans) {
				ability(level, planet, titan);
			}
		}
	}

	/** Onde de choc autour du titan. */
	private static void ability(ServerLevel level, Planet planet, Mob titan) {
		ParticleOptions particle = switch (planet) {
			case SYLVARA -> ParticleTypes.SPORE_BLOSSOM_AIR;
			case CRYON -> ParticleTypes.SNOWFLAKE;
			case PYRAX -> ParticleTypes.FLAME;
			case THALASSA -> ParticleTypes.GLOW;
			case ARIDIA -> ParticleTypes.WHITE_ASH;
			case UMBRA -> ParticleTypes.SCULK_SOUL;
			case SELENE -> ParticleTypes.END_ROD;
		};
		for (double r = 3.0; r <= ABILITY_RANGE; r += 3.0) {
			WeatherSpectacle.ring(level, particle, titan.getX(), titan.getY() + 0.5, titan.getZ(), r, 24);
		}
		level.playSound(null, titan.getX(), titan.getY(), titan.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 0.6F);
		for (ServerPlayer p : level.players()) {
			if (p.isSpectator() || p.isCreative() || p.distanceTo(titan) > ABILITY_RANGE) {
				continue;
			}
			double dx = p.getX() - titan.getX();
			double dz = p.getZ() - titan.getZ();
			double d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
			switch (planet) {
				case SYLVARA -> p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
				case CRYON -> {
					p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
					p.setTicksFrozen(p.getTicksRequiredToFreeze() + 60);
				}
				case PYRAX -> {
					p.igniteForSeconds(4.0F);
					p.push(dx / d * 0.9, 0.35, dz / d * 0.9);
					p.hurtMarked = true;
				}
				case THALASSA -> {
					p.push(-dx / d * 0.9, 0.1, -dz / d * 0.9);
					p.hurtMarked = true;
					p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 100, 0));
				}
				case ARIDIA -> {
					p.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 1));
					p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 120, 1));
				}
				case UMBRA -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 140, 0));
				case SELENE -> {
					p.push(dx / d * 0.4, 0.6, dz / d * 0.4);
					p.hurtMarked = true;
				}
			}
		}
	}
}
