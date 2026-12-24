// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Les créatures et les titans. Chacune étend un mob vanilla : son modèle PLACEHOLDER est celui du mob vanilla,
 * en attendant les modèles Blockbench (voir README, section « Remplacer un modèle »).
 */
public final class Fauna {
	// --- classes (comportement hérité du mob vanilla) ---
	public static final class SporeHopper extends Rabbit {
		public SporeHopper(EntityType<? extends Rabbit> type, Level level) {
			super(type, level);
		}

		@Override
		public SporeHopper getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return SPORE_HOPPER.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class VenomStalker extends Spider {
		public VenomStalker(EntityType<? extends Spider> type, Level level) {
			super(type, level);
		}
	}

	public static final class FrostYak extends Sheep {
		public FrostYak(EntityType<? extends Sheep> type, Level level) {
			super(type, level);
		}

		@Override
		public FrostYak getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return FROST_YAK.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class IceWisp extends Bat {
		public IceWisp(EntityType<? extends Bat> type, Level level) {
			super(type, level);
		}
	}

	public static final class CinderCrawler extends Silverfish {
		public CinderCrawler(EntityType<? extends Silverfish> type, Level level) {
			super(type, level);
		}
	}

	public static final class AshDrake extends Bee {
		public AshDrake(EntityType<? extends Bee> type, Level level) {
			super(type, level);
		}

		@Override
		public AshDrake getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return ASH_DRAKE.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class GlowRay extends Cod {
		public GlowRay(EntityType<? extends Cod> type, Level level) {
			super(type, level);
		}
	}

	public static final class AbyssAngler extends Guardian {
		public AbyssAngler(EntityType<? extends Guardian> type, Level level) {
			super(type, level);
		}
	}

	public static final class MossSloth extends Cow {
		public MossSloth(EntityType<? extends Cow> type, Level level) {
			super(type, level);
		}

		@Override
		public MossSloth getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return MOSS_SLOTH.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class BlizzardWraith extends Phantom {
		public BlizzardWraith(EntityType<? extends Phantom> type, Level level) {
			super(type, level);
		}
	}

	public static final class MagmaHog extends Pig {
		public MagmaHog(EntityType<? extends Pig> type, Level level) {
			super(type, level);
		}

		@Override
		public MagmaHog getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return MAGMA_HOG.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class TideCrab extends Endermite {
		public TideCrab(EntityType<? extends Endermite> type, Level level) {
			super(type, level);
		}
	}

	public static final class SporeMatriarch extends Spider {
		public SporeMatriarch(EntityType<? extends Spider> type, Level level) {
			super(type, level);
		}
	}

	public static final class FrostSovereign extends Phantom {
		public FrostSovereign(EntityType<? extends Phantom> type, Level level) {
			super(type, level);
		}
	}

	public static final class MagmaColossus extends Endermite {
		public MagmaColossus(EntityType<? extends Endermite> type, Level level) {
			super(type, level);
		}
	}

	public static final class AbyssLeviathan extends Guardian {
		public AbyssLeviathan(EntityType<? extends Guardian> type, Level level) {
			super(type, level);
		}
	}

	public static final class DuneHopper extends Rabbit {
		public DuneHopper(EntityType<? extends Rabbit> type, Level level) {
			super(type, level);
		}

		@Override
		public DuneHopper getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return DUNE_HOPPER.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class SandScorpion extends Spider {
		public SandScorpion(EntityType<? extends Spider> type, Level level) {
			super(type, level);
		}
	}

	public static final class ShadeMoth extends Bat {
		public ShadeMoth(EntityType<? extends Bat> type, Level level) {
			super(type, level);
		}
	}

	public static final class VoidStalker extends Spider {
		public VoidStalker(EntityType<? extends Spider> type, Level level) {
			super(type, level);
		}
	}

	public static final class MoonHopper extends Rabbit {
		public MoonHopper(EntityType<? extends Rabbit> type, Level level) {
			super(type, level);
		}

		@Override
		public MoonHopper getBreedOffspring(ServerLevel level, AgeableMob partner) {
			return MOON_HOPPER.create(level, EntitySpawnReason.BREEDING);
		}
	}

	public static final class RegolithMite extends Endermite {
		public RegolithMite(EntityType<? extends Endermite> type, Level level) {
			super(type, level);
		}
	}

	public static final class ScorpionEmperor extends Spider {
		public ScorpionEmperor(EntityType<? extends Spider> type, Level level) {
			super(type, level);
		}
	}

	public static final class ShadowDevourer extends Phantom {
		public ShadowDevourer(EntityType<? extends Phantom> type, Level level) {
			super(type, level);
		}
	}

	public static final class RegolithColossus extends Silverfish {
		public RegolithColossus(EntityType<? extends Silverfish> type, Level level) {
			super(type, level);
		}
	}

	// --- types ---
	public static final EntityType<DuneHopper> DUNE_HOPPER;
	public static final EntityType<SandScorpion> SAND_SCORPION;
	public static final EntityType<ShadeMoth> SHADE_MOTH;
	public static final EntityType<VoidStalker> VOID_STALKER;
	public static final EntityType<MoonHopper> MOON_HOPPER;
	public static final EntityType<RegolithMite> REGOLITH_MITE;
	public static final EntityType<ScorpionEmperor> SCORPION_EMPEROR;
	public static final EntityType<ShadowDevourer> SHADOW_DEVOURER;
	public static final EntityType<RegolithColossus> REGOLITH_COLOSSUS;
	public static final EntityType<SporeMatriarch> SPORE_MATRIARCH;
	public static final EntityType<FrostSovereign> FROST_SOVEREIGN;
	public static final EntityType<MagmaColossus> MAGMA_COLOSSUS;
	public static final EntityType<AbyssLeviathan> ABYSS_LEVIATHAN;
	public static final EntityType<MossSloth> MOSS_SLOTH;
	public static final EntityType<BlizzardWraith> BLIZZARD_WRAITH;
	public static final EntityType<MagmaHog> MAGMA_HOG;
	public static final EntityType<TideCrab> TIDE_CRAB;
	public static final EntityType<SporeHopper> SPORE_HOPPER;
	public static final EntityType<VenomStalker> VENOM_STALKER;
	public static final EntityType<FrostYak> FROST_YAK;
	public static final EntityType<IceWisp> ICE_WISP;
	public static final EntityType<CinderCrawler> CINDER_CRAWLER;
	public static final EntityType<AshDrake> ASH_DRAKE;
	public static final EntityType<GlowRay> GLOW_RAY;
	public static final EntityType<AbyssAngler> ABYSS_ANGLER;

	static {
		ResourceKey<EntityType<?>> k1 = key("spore_hopper");
		SPORE_HOPPER = Registry.register(BuiltInRegistries.ENTITY_TYPE, k1,
			Builder.of(SporeHopper::new, MobCategory.CREATURE).sized(0.6F, 0.6F).clientTrackingRange(8).build(k1));
		ResourceKey<EntityType<?>> k2 = key("venom_stalker");
		VENOM_STALKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, k2,
			Builder.of(VenomStalker::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(8).build(k2));
		ResourceKey<EntityType<?>> k3 = key("frost_yak");
		FROST_YAK = Registry.register(BuiltInRegistries.ENTITY_TYPE, k3,
			Builder.of(FrostYak::new, MobCategory.CREATURE).sized(1.2F, 1.5F).clientTrackingRange(10).build(k3));
		ResourceKey<EntityType<?>> k4 = key("ice_wisp");
		ICE_WISP = Registry.register(BuiltInRegistries.ENTITY_TYPE, k4,
			Builder.of(IceWisp::new, MobCategory.AMBIENT).sized(0.6F, 0.7F).clientTrackingRange(5).build(k4));
		ResourceKey<EntityType<?>> k5 = key("cinder_crawler");
		CINDER_CRAWLER = Registry.register(BuiltInRegistries.ENTITY_TYPE, k5,
			Builder.of(CinderCrawler::new, MobCategory.MONSTER).sized(0.6F, 0.4F).clientTrackingRange(8).build(k5));
		ResourceKey<EntityType<?>> k6 = key("ash_drake");
		ASH_DRAKE = Registry.register(BuiltInRegistries.ENTITY_TYPE, k6,
			Builder.of(AshDrake::new, MobCategory.CREATURE).sized(0.7F, 0.6F).clientTrackingRange(8).build(k6));
		ResourceKey<EntityType<?>> k7 = key("glow_ray");
		GLOW_RAY = Registry.register(BuiltInRegistries.ENTITY_TYPE, k7,
			Builder.of(GlowRay::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.3F).clientTrackingRange(4).build(k7));
		ResourceKey<EntityType<?>> k8 = key("abyss_angler");
		ABYSS_ANGLER = Registry.register(BuiltInRegistries.ENTITY_TYPE, k8,
			Builder.of(AbyssAngler::new, MobCategory.MONSTER).sized(0.85F, 0.85F).clientTrackingRange(8).build(k8));
	}

	static {
		ResourceKey<EntityType<?>> k9 = key("moss_sloth");
		MOSS_SLOTH = Registry.register(BuiltInRegistries.ENTITY_TYPE, k9,
			Builder.of(MossSloth::new, MobCategory.CREATURE).sized(0.9F, 1.4F).clientTrackingRange(10).build(k9));
		ResourceKey<EntityType<?>> k10 = key("blizzard_wraith");
		BLIZZARD_WRAITH = Registry.register(BuiltInRegistries.ENTITY_TYPE, k10,
			Builder.of(BlizzardWraith::new, MobCategory.MONSTER).sized(0.9F, 0.5F).clientTrackingRange(8).build(k10));
		ResourceKey<EntityType<?>> k11 = key("magma_hog");
		MAGMA_HOG = Registry.register(BuiltInRegistries.ENTITY_TYPE, k11,
			Builder.of(MagmaHog::new, MobCategory.CREATURE).sized(0.9F, 0.9F).fireImmune().clientTrackingRange(10).build(k11));
		ResourceKey<EntityType<?>> k12 = key("tide_crab");
		TIDE_CRAB = Registry.register(BuiltInRegistries.ENTITY_TYPE, k12,
			Builder.of(TideCrab::new, MobCategory.MONSTER).sized(0.5F, 0.35F).clientTrackingRange(8).build(k12));
	}

	static {
		ResourceKey<EntityType<?>> spore_matriarch = key("spore_matriarch");
		SPORE_MATRIARCH = Registry.register(BuiltInRegistries.ENTITY_TYPE, spore_matriarch,
			Builder.of(SporeMatriarch::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(10).build(spore_matriarch));
		ResourceKey<EntityType<?>> frost_sovereign = key("frost_sovereign");
		FROST_SOVEREIGN = Registry.register(BuiltInRegistries.ENTITY_TYPE, frost_sovereign,
			Builder.of(FrostSovereign::new, MobCategory.MONSTER).sized(0.9F, 0.5F).clientTrackingRange(10).build(frost_sovereign));
		ResourceKey<EntityType<?>> magma_colossus = key("magma_colossus");
		MAGMA_COLOSSUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, magma_colossus,
			Builder.of(MagmaColossus::new, MobCategory.MONSTER).sized(0.4F, 0.3F).fireImmune().clientTrackingRange(10).build(magma_colossus));
		ResourceKey<EntityType<?>> abyss_leviathan = key("abyss_leviathan");
		ABYSS_LEVIATHAN = Registry.register(BuiltInRegistries.ENTITY_TYPE, abyss_leviathan,
			Builder.of(AbyssLeviathan::new, MobCategory.MONSTER).sized(0.85F, 0.85F).clientTrackingRange(10).build(abyss_leviathan));
	}

	static {
		ResourceKey<EntityType<?>> dune_hopper = key("dune_hopper");
		DUNE_HOPPER = Registry.register(BuiltInRegistries.ENTITY_TYPE, dune_hopper,
			Builder.of(DuneHopper::new, MobCategory.CREATURE).sized(0.6F, 0.6F).clientTrackingRange(10).build(dune_hopper));
		ResourceKey<EntityType<?>> sand_scorpion = key("sand_scorpion");
		SAND_SCORPION = Registry.register(BuiltInRegistries.ENTITY_TYPE, sand_scorpion,
			Builder.of(SandScorpion::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(10).build(sand_scorpion));
		ResourceKey<EntityType<?>> shade_moth = key("shade_moth");
		SHADE_MOTH = Registry.register(BuiltInRegistries.ENTITY_TYPE, shade_moth,
			Builder.of(ShadeMoth::new, MobCategory.AMBIENT).sized(0.6F, 0.7F).clientTrackingRange(10).build(shade_moth));
		ResourceKey<EntityType<?>> void_stalker = key("void_stalker");
		VOID_STALKER = Registry.register(BuiltInRegistries.ENTITY_TYPE, void_stalker,
			Builder.of(VoidStalker::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(10).build(void_stalker));
		ResourceKey<EntityType<?>> moon_hopper = key("moon_hopper");
		MOON_HOPPER = Registry.register(BuiltInRegistries.ENTITY_TYPE, moon_hopper,
			Builder.of(MoonHopper::new, MobCategory.CREATURE).sized(0.6F, 0.6F).clientTrackingRange(10).build(moon_hopper));
		ResourceKey<EntityType<?>> regolith_mite = key("regolith_mite");
		REGOLITH_MITE = Registry.register(BuiltInRegistries.ENTITY_TYPE, regolith_mite,
			Builder.of(RegolithMite::new, MobCategory.MONSTER).sized(0.5F, 0.35F).clientTrackingRange(10).build(regolith_mite));
		ResourceKey<EntityType<?>> scorpion_emperor = key("scorpion_emperor");
		SCORPION_EMPEROR = Registry.register(BuiltInRegistries.ENTITY_TYPE, scorpion_emperor,
			Builder.of(ScorpionEmperor::new, MobCategory.MONSTER).sized(1.4F, 0.9F).clientTrackingRange(10).build(scorpion_emperor));
		ResourceKey<EntityType<?>> shadow_devourer = key("shadow_devourer");
		SHADOW_DEVOURER = Registry.register(BuiltInRegistries.ENTITY_TYPE, shadow_devourer,
			Builder.of(ShadowDevourer::new, MobCategory.MONSTER).sized(0.9F, 0.5F).clientTrackingRange(10).build(shadow_devourer));
		ResourceKey<EntityType<?>> regolith_colossus = key("regolith_colossus");
		REGOLITH_COLOSSUS = Registry.register(BuiltInRegistries.ENTITY_TYPE, regolith_colossus,
			Builder.of(RegolithColossus::new, MobCategory.MONSTER).sized(0.4F, 0.3F).clientTrackingRange(10).build(regolith_colossus));
	}

	private Fauna() {
	}

	private static ResourceKey<EntityType<?>> key(String name) {
		return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, name));
	}

	/** Attributs par défaut et règles d'apparition. */
	static void init() {
		FabricDefaultAttributeRegistry.register(SPORE_HOPPER, Rabbit.createAttributes());
		FabricDefaultAttributeRegistry.register(VENOM_STALKER,
			Spider.createAttributes().add(Attributes.MAX_HEALTH, 24.0).add(Attributes.ATTACK_DAMAGE, 3.0));
		FabricDefaultAttributeRegistry.register(FROST_YAK, Sheep.createAttributes().add(Attributes.MAX_HEALTH, 18.0));
		FabricDefaultAttributeRegistry.register(ICE_WISP, Bat.createAttributes());
		FabricDefaultAttributeRegistry.register(CINDER_CRAWLER,
			Silverfish.createAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.ATTACK_DAMAGE, 2.0));
		FabricDefaultAttributeRegistry.register(ASH_DRAKE, Bee.createAttributes());
		FabricDefaultAttributeRegistry.register(GLOW_RAY, Cod.createAttributes());
		FabricDefaultAttributeRegistry.register(ABYSS_ANGLER, Guardian.createAttributes());

		FabricDefaultAttributeRegistry.register(MOSS_SLOTH, Cow.createAttributes().add(Attributes.MAX_HEALTH, 16.0));
		FabricDefaultAttributeRegistry.register(BLIZZARD_WRAITH,
			Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.ATTACK_DAMAGE, 4.0));
		FabricDefaultAttributeRegistry.register(MAGMA_HOG, Pig.createAttributes().add(Attributes.MAX_HEALTH, 14.0));
		FabricDefaultAttributeRegistry.register(TIDE_CRAB,
			Endermite.createAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.ATTACK_DAMAGE, 3.0));
		FabricDefaultAttributeRegistry.register(SPORE_MATRIARCH, Spider.createAttributes()
			.add(Attributes.MAX_HEALTH, 150.0).add(Attributes.ATTACK_DAMAGE, 8.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 2.5));
		FabricDefaultAttributeRegistry.register(FROST_SOVEREIGN, Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 130.0).add(Attributes.ATTACK_DAMAGE, 8.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 3.5));
		FabricDefaultAttributeRegistry.register(MAGMA_COLOSSUS, Endermite.createAttributes()
			.add(Attributes.MAX_HEALTH, 180.0).add(Attributes.ATTACK_DAMAGE, 10.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 6.0));
		FabricDefaultAttributeRegistry.register(ABYSS_LEVIATHAN, Guardian.createAttributes()
			.add(Attributes.MAX_HEALTH, 160.0).add(Attributes.ATTACK_DAMAGE, 9.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 2.8));
		FabricDefaultAttributeRegistry.register(DUNE_HOPPER, Rabbit.createAttributes());
		FabricDefaultAttributeRegistry.register(SAND_SCORPION,
			Spider.createAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.ATTACK_DAMAGE, 4.0));
		FabricDefaultAttributeRegistry.register(SHADE_MOTH, Bat.createAttributes());
		FabricDefaultAttributeRegistry.register(VOID_STALKER,
			Spider.createAttributes().add(Attributes.MAX_HEALTH, 26.0).add(Attributes.ATTACK_DAMAGE, 4.0));
		FabricDefaultAttributeRegistry.register(MOON_HOPPER, Rabbit.createAttributes().add(Attributes.MAX_HEALTH, 8.0));
		FabricDefaultAttributeRegistry.register(REGOLITH_MITE,
			Endermite.createAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.ATTACK_DAMAGE, 3.0));
		FabricDefaultAttributeRegistry.register(SCORPION_EMPEROR, Spider.createAttributes()
			.add(Attributes.MAX_HEALTH, 170.0).add(Attributes.ATTACK_DAMAGE, 9.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 3.0));
		FabricDefaultAttributeRegistry.register(SHADOW_DEVOURER, Monster.createMonsterAttributes()
			.add(Attributes.MAX_HEALTH, 150.0).add(Attributes.ATTACK_DAMAGE, 9.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 4.0));
		FabricDefaultAttributeRegistry.register(REGOLITH_COLOSSUS, Silverfish.createAttributes()
			.add(Attributes.MAX_HEALTH, 180.0).add(Attributes.ATTACK_DAMAGE, 9.0)
			.add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.SCALE, 5.5));
		land(DUNE_HOPPER);
		land(SAND_SCORPION);
		land(SHADE_MOTH);
		land(VOID_STALKER);
		land(MOON_HOPPER);
		land(REGOLITH_MITE);
		land(MOSS_SLOTH);
		land(BLIZZARD_WRAITH);
		land(MAGMA_HOG);
		land(TIDE_CRAB);
		land(SPORE_HOPPER);
		land(VENOM_STALKER);
		land(FROST_YAK);
		land(ICE_WISP);
		land(CINDER_CRAWLER);
		land(ASH_DRAKE);
		water(GLOW_RAY);
		water(ABYSS_ANGLER);
	}

	private static <T extends Mob> void land(EntityType<T> type) {
		SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mob::checkMobSpawnRules);
	}

	private static <T extends Mob> void water(EntityType<T> type) {
		SpawnPlacements.register(type, SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, Mob::checkMobSpawnRules);
	}
}
