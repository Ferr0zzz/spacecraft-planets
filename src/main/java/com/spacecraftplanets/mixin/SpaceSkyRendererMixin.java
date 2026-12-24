// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.mixin;

import com.mojang.blaze3d.textures.GpuTextureView;
import com.spacecraft.client.render.space.SpaceSkyRenderer;
import com.spacecraft.client.render.space.SpaceSkyState;
import com.spacecraft.space.earth.EarthLayout;
import com.spacecraft.space.earth.EarthMapping;
import com.spacecraftplanets.Planet;
import com.spacecraftplanets.client.PlanetMapsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dessine le cube de chaque planète, ses nuages et son atmosphère avec le même code que la Terre, juste avant le masque de profondeur (qui reste celui de la Terre seule).
 */
@Mixin(SpaceSkyRenderer.class)
public abstract class SpaceSkyRendererMixin {
	@Shadow
	private static int collectEarth(EarthMapping.Imposter imposter) {
		throw new AssertionError();
	}

	@Shadow
	private static int collectClouds(EarthMapping.Imposter imposter, float fade) {
		throw new AssertionError();
	}

	@Shadow
	private static int collectAtmosphere(EarthMapping.Imposter imposter, float fade) {
		throw new AssertionError();
	}

	@Shadow
	static float approachFade(double distance, double near, double far) {
		throw new AssertionError();
	}

	@Shadow
	private static void collectDepthMask(EarthLayout layout, int slice) {
		throw new AssertionError();
	}

	@org.spongepowered.asm.mixin.Unique
	private static boolean planets$masking;

	/**
	 * Les cubes sont dessinés sans écriture de profondeur : c'est l'ordre de dessin qui décide qui cache qui.
	 * On dessine donc du plus loin au plus proche. La Terre est déjà dessinée par SpaceCraft à ce stade : on la
	 * redessine à son rang seulement si une planète plus lointaine la chevauche à l'écran.
	 */
	@Inject(method = "collectDepthMask", at = @At("HEAD"))
	private static void planets$drawPlanets(EarthLayout earth, int slice, CallbackInfo ci) {
		if (planets$masking) {
			return; // appel interne pour le masque d'une planète
		}
		double x = SpaceSkyState.cameraX();
		double y = com.spacecraft.space.slice.SpaceSlices.toGlobalY(slice, SpaceSkyState.cameraY());
		double z = SpaceSkyState.cameraZ();
		Planet[] planets = Planet.values();
		double[] distance = new double[planets.length];
		boolean[] done = new boolean[planets.length];
		for (int i = 0; i < planets.length; i++) {
			distance[i] = EarthMapping.distanceToSurface(planets[i].layout(), x, y, z);
		}
		double earthDistance = EarthMapping.distanceToSurface(earth, x, y, z);
		boolean redrawEarth = false;
		for (int i = 0; i < planets.length; i++) {
			if (distance[i] > earthDistance && PlanetMapsClient.view(planets[i]) != null
					&& planets$overlap(earth, planets[i].layout(), x, y, z)) {
				redrawEarth = true;
			}
		}
		for (int n = 0; n < planets.length; n++) {
			int far = -1;
			for (int i = 0; i < planets.length; i++) {
				if (!done[i] && (far < 0 || distance[i] > distance[far])) {
					far = i;
				}
			}
			done[far] = true;
			if (redrawEarth && earthDistance > distance[far]) {
				planets$body(earth, slice, earthDistance, null, true);
				redrawEarth = false;
			}
			GpuTextureView view = PlanetMapsClient.view(planets[far]);
			if (view != null) {
				planets$body(planets[far].layout(), slice, distance[far], view, !planets[far].airless);
			}
		}
		if (redrawEarth) {
			planets$body(earth, slice, earthDistance, null, true);
		}
		// Masques de profondeur des planètes : un vaisseau situé derrière est caché, comme avec la Terre.
		planets$masking = true;
		try {
			for (Planet planet : planets) {
				collectDepthMask(planet.layout(), slice);
			}
		} finally {
			planets$masking = false;
		}
	}

	/** Dessine un astre ; view == null garde la texture de la Terre. */
	private static void planets$body(EarthLayout layout, int slice, double distance, GpuTextureView view, boolean air) {
		EarthMapping.Imposter imposter = EarthMapping.imposter(layout, slice, SpaceSkyState.cameraX(),
			SpaceSkyState.cameraY(), SpaceSkyState.cameraZ(), SpaceSkyState.depthFar());
		if (imposter == null) {
			return;
		}
		PlanetMapsClient.override = view;
		try {
			collectEarth(imposter);
			if (air) {
				collectClouds(imposter, approachFade(distance, 48.0, 384.0));
				collectAtmosphere(imposter, approachFade(distance, 64.0, 0.5 * layout.halfSize()));
			}
		} finally {
			PlanetMapsClient.override = null;
		}
	}

	/** Les sphères englobant deux cubes se recouvrent-elles, vues depuis la caméra ? */
	private static boolean planets$overlap(EarthLayout a, EarthLayout b, double x, double y, double z) {
		double ax = a.centerX() - x, ay = a.centerY() - y, az = a.centerZ() - z;
		double bx = b.centerX() - x, by = b.centerY() - y, bz = b.centerZ() - z;
		double la = Math.sqrt(ax * ax + ay * ay + az * az);
		double lb = Math.sqrt(bx * bx + by * by + bz * bz);
		double ra = a.halfSize() * Math.sqrt(3.0);
		double rb = b.halfSize() * Math.sqrt(3.0);
		if (la <= ra || lb <= rb) {
			return true;
		}
		double cos = (ax * bx + ay * by + az * bz) / (la * lb);
		return Math.acos(Math.max(-1.0, Math.min(1.0, cos))) < Math.asin(ra / la) + Math.asin(rb / lb);
	}
}
