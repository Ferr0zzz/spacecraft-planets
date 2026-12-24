// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import java.util.SplittableRandom;

/**
 * Où se trouvent les planètes et leurs balises : tirage déterministe à partir de la graine du monde, donc identique à chaque
 * lancement et différent d'un monde à l'autre. Partie pure (aucune classe de Minecraft).
 * Toutes les planètes restent dans la tranche spatiale 0, loin de la Terre, du point de départ et les unes des autres.
 */
final class PlanetPlacement {
	/** Centre de la Terre de SpaceCraft (EarthLayout). */
	private static final double EARTH_X = -2048.0;
	private static final double EARTH_Z = -2048.0;
	static final double MIN_FROM_EARTH = 3400.0;
	static final double MAX_FROM_EARTH = 9500.0;
	static final double MIN_BETWEEN = 2800.0;
	static final double MIN_FROM_START = 2200.0;
	static final double MAX_HEIGHT = 850.0;

	private PlanetPlacement() {
	}

	/** Centres {x, y, z} des {@code count} planètes. */
	static double[][] positions(long seed, int count) {
		SplittableRandom rng = new SplittableRandom(seed ^ 0x504C414E45545331L);
		double[][] out = new double[count][];
		for (int i = 0; i < count; i++) {
			for (int attempt = 0; attempt < 4000 && out[i] == null; attempt++) {
				double angle = rng.nextDouble(Math.PI * 2.0);
				double radius = rng.nextDouble(MIN_FROM_EARTH, MAX_FROM_EARTH);
				double x = EARTH_X + Math.cos(angle) * radius;
				double z = EARTH_Z + Math.sin(angle) * radius;
				double y = rng.nextDouble(-MAX_HEIGHT, MAX_HEIGHT);
				if (Math.hypot(x, z) < MIN_FROM_START) {
					continue;
				}
				boolean free = true;
				for (int j = 0; j < i && free; j++) {
					double dx = out[j][0] - x;
					double dy = out[j][1] - y;
					double dz = out[j][2] - z;
					free = dx * dx + dy * dy + dz * dz >= MIN_BETWEEN * MIN_BETWEEN;
				}
				if (free) {
					out[i] = new double[] {Math.rint(x), Math.rint(y), Math.rint(z)};
				}
			}
			if (out[i] == null) {
				// Jamais atteint en pratique : anneau de secours bien au-delà de la zone tirée.
				double angle = Math.PI * 2.0 * i / count;
				out[i] = new double[] {Math.rint(EARTH_X + Math.cos(angle) * 13000.0), 0.0, Math.rint(EARTH_Z + Math.sin(angle) * 13000.0)};
			}
		}
		return out;
	}

	/** Position {x, z} de la balise ancienne sur chaque planète, à 300 à 700 blocs de l'origine. */
	static int[][] beacons(long seed, int count) {
		SplittableRandom rng = new SplittableRandom(seed ^ 0x42414C4953455331L);
		int[][] out = new int[count][];
		for (int i = 0; i < count; i++) {
			double angle = rng.nextDouble(Math.PI * 2.0);
			double radius = rng.nextDouble(300.0, 700.0);
			// Centrée dans un chunk : la structure tient dans un seul chunk.
			int x = (((int) Math.floor(Math.cos(angle) * radius)) >> 4 << 4) + 8;
			int z = (((int) Math.floor(Math.sin(angle) * radius)) >> 4 << 4) + 8;
			out[i] = new int[] {x, z};
		}
		return out;
	}
}
