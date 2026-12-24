// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.client;

import com.spacecraftplanets.Planet;
import com.spacecraftplanets.PlanetWeatherPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Effets d'écran animés selon la météo (flocons, pluie, braises, aurore, éclairs...), dessinés sous le HUD.
 * L'intensité monte et descend en douceur ; sous un abri, les effets s'atténuent.
 * L'ordre des cas suit l'énumération PlanetWeather.Event du serveur.
 */
public final class PlanetWeatherHud implements HudElement {
	private static int event = -1;
	private static float target;
	private static float shown;
	private static float shelter = 1.0F;
	private static long lastSeen;
	private static long lastFrame;

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(PlanetWeatherPayload.TYPE, (payload, context) -> context.client().execute(() -> {
			if (payload.event() >= 0) {
				event = payload.event();
			}
			target = payload.event() < 0 ? 0.0F : Math.max(0, Math.min(100, payload.intensity())) / 100.0F;
			lastSeen = System.currentTimeMillis();
		}));
		HudElementRegistry.addFirst(Identifier.fromNamespaceAndPath(com.spacecraftplanets.SpaceCraftPlanets.MOD_ID, "weather_tint"), new PlanetWeatherHud());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		float dt = Math.min(0.1F, (now - lastFrame) / 1000.0F);
		lastFrame = now;
		if (mc.level == null || mc.player == null || Planet.byKey(mc.level.dimension()) == null || now - lastSeen > 3000L) {
			shown = 0.0F;
			return;
		}
		shown += (target - shown) * Math.min(1.0F, dt * 2.0F);
		boolean covered = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, mc.player.getBlockX(), mc.player.getBlockZ())
			> mc.player.getBlockY() + 1;
		shelter += ((covered ? 0.2F : 1.0F) - shelter) * Math.min(1.0F, dt * 3.0F);
		float k = shown * shelter;
		if (event < 0 || k < 0.02F) {
			return;
		}
		int w = g.guiWidth();
		int h = g.guiHeight();
		double t = (now % 3_600_000L) / 1000.0;
		switch (event) {
			case 0 -> { // spores : nuage verdâtre et graines qui dérivent
				g.fill(0, 0, w, h, argb(0.20F * k, 0x6FAA32));
				for (int i = 0; i < 90 * k; i++) {
					int x = wrap(rand(i, 1) * w + t * (8 + rand(i, 2) * 22) + Math.sin(t + i) * 12, w);
					int y = wrap(rand(i, 3) * h + t * (6 + rand(i, 4) * 14), h);
					int s = 2 + (int) (rand(i, 5) * 3);
					g.fill(x, y, x + s, y + s, argb(0.55F * k, i % 4 == 0 ? 0xC77BF0 : 0xB6F25A));
				}
			}
			case 1 -> rain(g, w, h, t, k, 110, 0x9AE030, 0x3C9AB020);
			case 2 -> { // blizzard : neige chassée à l'horizontale et bords givrés
				g.fill(0, 0, w, h, argb(0.22F * k, 0xE8F2FF));
				for (int i = 0; i < 260 * k; i++) {
					double speed = 220 + rand(i, 2) * 380;
					int x = wrap(rand(i, 1) * w + t * speed, w);
					int y = wrap(rand(i, 3) * h + t * speed * 0.28 + Math.sin(t * 3 + i) * 6, h);
					int len = 2 + (int) (rand(i, 4) * 7);
					g.fill(x, y, x + len, y + 2, argb((0.45F + rand(i, 5) * 0.4F) * k, 0xFFFFFF));
				}
				vignette(g, w, h, 0.55F * k, 0xDDEEFF);
			}
			case 3 -> { // aurore : rideaux de lumière qui ondulent en haut de l'écran
				for (int x = 0; x < w; x += 4) {
					double wave = Math.sin(x * 0.021 + t * 0.7) + Math.sin(x * 0.008 - t * 0.4);
					int top = (int) (h * 0.03 + wave * h * 0.025);
					int len = (int) (h * (0.16 + 0.07 * Math.sin(x * 0.045 + t * 1.3)));
					int rgb = Math.sin(x * 0.012 + t * 0.25) > 0 ? 0x40F0B0 : 0x8070FF;
					for (int step = 0; step < 6; step++) {
						g.fill(x, Math.max(0, top + len * step / 6), x + 4, Math.max(0, top + len * (step + 1) / 6),
							argb(0.30F * k * (1.0F - step / 6.0F), rgb));
					}
				}
			}
			case 4 -> { // éruption : ciel rouge pulsant et braises montantes
				float pulse = (float) (0.8 + 0.2 * Math.sin(t * 4.5));
				g.fill(0, 0, w, h, argb(0.16F * k * pulse, 0xFF4A10));
				vignette(g, w, h, 0.6F * k * pulse, 0x801800);
				for (int i = 0; i < 80 * k; i++) {
					int x = wrap(rand(i, 1) * w + Math.sin(t * 2 + i) * 15, w);
					int y = h - 1 - wrap(rand(i, 3) * h + t * (25 + rand(i, 4) * 70), h);
					int s = 1 + (int) (rand(i, 5) * 3);
					g.fill(x, y, x + s, y + s, argb(0.9F * k, i % 3 == 0 ? 0xFFD050 : 0xFF6A18));
				}
			}
			case 5 -> { // cendres : visibilité réduite, tourbillons gris
				g.fill(0, 0, w, h, argb(0.36F * k, 0x5A534E));
				for (int i = 0; i < 220 * k; i++) {
					int x = wrap(rand(i, 1) * w + t * (60 + rand(i, 2) * 160), w);
					int y = wrap(rand(i, 3) * h + t * 30 + Math.sin(t * 2 + i) * 18, h);
					int s = 2 + (int) (rand(i, 5) * 3);
					g.fill(x, y, x + s, y + s, argb(0.65F * k, i % 2 == 0 ? 0x2A2624 : 0x9A948E));
				}
				vignette(g, w, h, 0.85F * k, 0x1A1614);
			}
			case 6 -> { // orage : pluie battante et éclairs irréguliers
				rain(g, w, h, t, k, 170, 0xA0C8FF, 0x55101840);
				long slot = now / 120L;
				if (rand((int) (slot % 100000L), 9) > 0.975F) {
					g.fill(0, 0, w, h, argb(0.45F * k, 0xDDEEFF));
				}
			}
			case 7 -> { // marée lumineuse : bulles bioluminescentes
				g.fill(0, 0, w, h, argb(0.10F * k, 0x30D8FF));
				for (int i = 0; i < 60 * k; i++) {
					int x = wrap(rand(i, 1) * w + Math.sin(t + i) * 10, w);
					int y = h - 1 - wrap(rand(i, 3) * h + t * (12 + rand(i, 4) * 28), h);
					int s = 2 + (int) (rand(i, 5) * 3);
					float glow = (float) (0.35 + 0.35 * Math.sin(t * 3 + i));
					g.fill(x - 1, y - 1, x + s + 1, y + s + 1, argb(glow * 0.35F * k, 0x30D8FF));
					g.fill(x, y, x + s, y + s, argb((0.3F + glow) * k, 0xA0FFF0));
				}
			}
			case 8 -> { // tempête de sable : voile ocre et grains en rafales
				g.fill(0, 0, w, h, argb(0.34F * k, 0xC89040));
				for (int i = 0; i < 300 * k; i++) {
					double speed = 300 + rand(i, 2) * 420;
					int x = wrap(rand(i, 1) * w + t * speed, w);
					int y = wrap(rand(i, 3) * h + t * 40 + Math.sin(t * 4 + i) * 10, h);
					int len = 2 + (int) (rand(i, 4) * 9);
					g.fill(x, y, x + len, y + 1, argb(0.75F * k, i % 3 == 0 ? 0xFFE0A0 : 0x8A5A20));
				}
				vignette(g, w, h, 0.8F * k, 0x6A4410);
			}
			case 9 -> { // canicule : éblouissement et air qui tremble
				float pulse = (float) (0.75 + 0.25 * Math.sin(t * 1.7));
				g.fill(0, 0, w, h, argb(0.10F * k * pulse, 0xFFD070));
				for (int y = h / 2; y < h; y += 7) {
					int shift = (int) (Math.sin(t * 5 + y * 0.12) * 14);
					g.fill(shift, y, w + shift, y + 1, argb(0.14F * k * (y - h / 2.0F) / (h / 2.0F), 0xFFF0C0));
				}
				vignette(g, w, h, 0.45F * k * pulse, 0xE06000);
			}
			case 10 -> { // éclipse : l'obscurité se referme, des yeux apparaissent
				vignette(g, w, h, 1.0F * k, 0x000000);
				g.fill(0, 0, w, h, argb(0.28F * k, 0x0A0018));
				long slot = now / 2600L;
				for (int i = 0; i < 3; i++) {
					int x = (int) (rand((int) (slot % 10000L) + i, 11) * w);
					int y = (int) (rand((int) (slot % 10000L) + i, 12) * h * 0.8F);
					float a = (float) Math.sin((now % 2600L) / 2600.0 * Math.PI) * k;
					g.fill(x, y, x + 3, y + 2, argb(a, 0xC060FF));
					g.fill(x + 8, y, x + 11, y + 2, argb(a, 0xC060FF));
				}
			}
			case 11 -> { // pluie d'étoiles : traînées obliques
				for (int i = 0; i < 26 * k; i++) {
					double speed = 160 + rand(i, 2) * 260;
					int x = wrap(rand(i, 1) * w + t * speed, w);
					int y = wrap(rand(i, 3) * h + t * speed * 0.6, h);
					for (int s = 0; s < 8; s++) {
						g.fill(x - s * 3, y - s * 2, x - s * 3 + 2, y - s * 2 + 2,
							argb(k * (1.0F - s / 8.0F), i % 3 == 0 ? 0xFFE8A0 : 0xC0D0FF));
					}
				}
			}
			case 12 -> { // météores : alerte rouge sur les bords
				float pulse = (float) (0.5 + 0.5 * Math.sin(t * 6.0));
				vignette(g, w, h, 0.45F * k * pulse, 0xA01000);
				for (int i = 0; i < 50 * k; i++) {
					int x = wrap(rand(i, 1) * w - t * 30, w);
					int y = wrap(rand(i, 3) * h + t * (20 + rand(i, 4) * 40), h);
					g.fill(x, y, x + 2, y + 2, argb(0.8F * k, 0xA8A0A0));
				}
			}
			case 13 -> { // éruption solaire : lumière blanche et parasites
				float pulse = (float) (0.7 + 0.3 * Math.sin(t * 8.0));
				g.fill(0, 0, w, h, argb(0.14F * k * pulse, 0xFFF4C0));
				long slot = now / 60L;
				for (int i = 0; i < 24 * k; i++) {
					int y = (int) (rand(i + (int) (slot % 5000L), 13) * h);
					int x = (int) (rand(i + (int) (slot % 5000L), 14) * w);
					g.fill(x, y, x + 20 + (int) (rand(i, 15) * 60), y + 1, argb(0.6F * k, 0xFFFFFF));
				}
				vignette(g, w, h, 0.5F * k, 0xFFB000);
			}
			default -> {
			}
		}
	}

	private static void rain(GuiGraphicsExtractor g, int w, int h, double t, float k, int drops, int rgb, int tint) {
		g.fill(0, 0, w, h, argb(((tint >>> 24) / 255.0F) * k, tint & 0xFFFFFF));
		for (int i = 0; i < drops * k; i++) {
			double speed = 260 + rand(i, 2) * 240;
			int y = wrap(rand(i, 3) * h + t * speed, h);
			int x = wrap(rand(i, 1) * w + t * speed * 0.18, w);
			int len = 6 + (int) (rand(i, 4) * 10);
			g.fill(x, y, x + 1, y + len, argb(0.55F * k, rgb));
		}
	}

	/** Assombrit ou blanchit les bords par bandes successives. */
	private static void vignette(GuiGraphicsExtractor g, int w, int h, float alpha, int rgb) {
		int step = Math.max(2, Math.min(w, h) / 40);
		for (int i = 0; i < 8; i++) {
			int color = argb(alpha * (8 - i) * (8 - i) / 64.0F, rgb);
			int a = i * step;
			int b = a + step;
			g.fill(a, a, w - a, b, color);
			g.fill(a, h - b, w - a, h - a, color);
			g.fill(a, b, b, h - b, color);
			g.fill(w - b, b, w - a, h - b, color);
		}
	}

	private static int argb(float alpha, int rgb) {
		return (Math.max(0, Math.min(255, (int) (alpha * 255.0F))) << 24) | (rgb & 0xFFFFFF);
	}

	private static int wrap(double v, int size) {
		return (int) Math.floorMod((long) v, (long) Math.max(1, size));
	}

	/** Pseudo-aléatoire stable dans [0, 1[ : chaque particule garde sa trajectoire. */
	private static float rand(int i, int salt) {
		int h = i * 374761393 + salt * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		h ^= h >>> 16;
		return (h & 0xFFFF) / 65536.0F;
	}
}
