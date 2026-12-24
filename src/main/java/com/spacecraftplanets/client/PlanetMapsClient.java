// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.spacecraft.space.earth.EarthFace;
import com.spacecraft.space.earth.EarthMapFormat;
import com.spacecraftplanets.Planet;
import com.spacecraftplanets.PlanetMapPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Cartes des planètes côté client : reçoit les indices de biomes et peint l'atlas 3x2 (même disposition que la Terre). */
public final class PlanetMapsClient {
	private static final int CELL = 512;
	private static final int[][] PALETTES = new int[Planet.values().length][];
	private static final byte[][] RAWS = new byte[Planet.values().length][];
	private static final DynamicTexture[] TEXTURES = new DynamicTexture[Planet.values().length];
	/** Texture utilisée à la place de celle de la Terre pendant le dessin d'une planète (voir le mixin). */
	public static GpuTextureView override;

	private PlanetMapsClient() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(PlanetMapPayload.TYPE, (payload, context) -> {
			try {
				byte[] raw = EarthMapFormat.decompress(payload.compressed(), EarthMapFormat.RAW_SIZE);
				EarthMapFormat.validate(payload.palette(), raw);
				context.client().execute(() -> accept(payload.planet(), payload.palette().clone(), raw));
			} catch (RuntimeException e) {
				com.spacecraftplanets.SpaceCraftPlanets.LOGGER.warn("Carte de planète invalide ignorée : {}", e.getMessage());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(PlanetMapsClient::clear));
	}

	private static void accept(int planet, int[] palette, byte[] raw) {
		if (planet < 0 || planet >= PALETTES.length) {
			return;
		}
		PALETTES[planet] = palette;
		RAWS[planet] = raw;
		release(planet);
	}

	private static void clear() {
		for (int i = 0; i < TEXTURES.length; i++) {
			PALETTES[i] = null;
			RAWS[i] = null;
			release(i);
		}
	}

	private static Identifier id(int planet) {
		return Identifier.fromNamespaceAndPath(com.spacecraftplanets.SpaceCraftPlanets.MOD_ID, "dynamic/planet_map_" + planet);
	}

	private static void release(int planet) {
		if (TEXTURES[planet] != null) {
			Minecraft.getInstance().getTextureManager().release(id(planet));
			TEXTURES[planet] = null;
		}
	}

	/** Vue de la texture de la planète, construite à la demande ; null tant que la carte n'est pas arrivée. */
	public static GpuTextureView view(Planet planet) {
		int k = planet.ordinal();
		if (TEXTURES[k] == null) {
			if (RAWS[k] == null) {
				return null;
			}
			NativeImage image = new NativeImage(CELL * 3, CELL * 2, false);
			for (EarthFace face : EarthFace.values()) {
				paintFace(image, face, PALETTES[k], RAWS[k], k);
			}
			DynamicTexture texture = new DynamicTexture(() -> "SpaceCraft planet map " + planet.id, image);
			Minecraft.getInstance().getTextureManager().register(id(k), texture);
			TEXTURES[k] = texture;
		}
		return TEXTURES[k].getTextureView();
	}

	private static void paintFace(NativeImage image, EarthFace face, int[] palette, byte[] raw, int planet) {
		int n = EarthMapFormat.resolution(face);
		int offset = EarthMapFormat.offset(face);
		int x0 = (face.ordinal() % 3) * CELL;
		int y0 = (face.ordinal() / 3) * CELL;
		for (int y = 0; y < CELL; y++) {
			int j = y * n / CELL;
			for (int x = 0; x < CELL; x++) {
				int i = x * n / CELL;
				int color = palette[raw[offset + j * n + i] & 255];
				image.setPixel(x0 + x, y0 + y, shade(color, noise(planet * 7 + face.ordinal(), x, y)));
			}
		}
	}

	/** Bruit de valeur à deux échelles, juste pour donner du relief à la photo. */
	private static double noise(int seed, int x, int y) {
		return 0.65 * smooth(seed, x / 24.0, y / 24.0) + 0.35 * smooth(seed + 101, x / 6.0, y / 6.0);
	}

	private static double smooth(int seed, double x, double y) {
		int x0 = (int) Math.floor(x);
		int y0 = (int) Math.floor(y);
		double fx = x - x0;
		double fy = y - y0;
		fx = fx * fx * (3 - 2 * fx);
		fy = fy * fy * (3 - 2 * fy);
		double top = hash(seed, x0, y0) * (1 - fx) + hash(seed, x0 + 1, y0) * fx;
		double bottom = hash(seed, x0, y0 + 1) * (1 - fx) + hash(seed, x0 + 1, y0 + 1) * fx;
		return top * (1 - fy) + bottom * fy;
	}

	private static double hash(int seed, int x, int y) {
		int h = seed * 374761393 + x * 668265263 + y * 1274126177;
		h = (h ^ (h >>> 13)) * 1274126177;
		h ^= h >>> 16;
		return (h & 0xFFFF) / 65535.0;
	}

	private static int shade(int argb, double n) {
		double k = 0.78 + 0.44 * n;
		int r = Math.min(255, (int) (((argb >> 16) & 255) * k));
		int g = Math.min(255, (int) (((argb >> 8) & 255) * k));
		int b = Math.min(255, (int) ((argb & 255) * k));
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
