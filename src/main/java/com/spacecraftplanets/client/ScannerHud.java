// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets.client;

import com.spacecraft.client.space.ClientEarth;
import com.spacecraft.space.slice.SpaceSlices;
import com.spacecraftplanets.Planet;
import com.spacecraftplanets.PlanetDiscoverPayload;
import com.spacecraftplanets.PlanetScanner;
import com.spacecraftplanets.PlanetSyncPayload;
import com.spacecraftplanets.SpaceCraftPlanets;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

/**
 * Scanner de signaux, à la manière d'une lunette d'écoute : chaque planète émet sur sa fréquence, le signal monte quand on
 * la vise, les bips accélèrent. Garder une planète inconnue au centre pendant trois secondes la découvre.
 * À la surface d'une planète, le scanner capte la balise ancienne.
 */
public final class ScannerHud implements HudElement {
	/** Demi-largeur (degrés) du faisceau d'écoute. */
	private static final double BEAM = 20.0;
	private static final double LOCK_ANGLE = 6.0;
	private static final float LOCK_SECONDS = 3.0F;
	private static final int[] COLORS = {0xB6F25A, 0xBFE6FF, 0xFF7A30, 0x40F0E0, 0xFFD060, 0xB080FF, 0xD8D8E0};

	/** Fréquence écoutée : -1 = toutes. */
	private static int tuned = -1;
	private static int discovered;
	private static int lockTarget = -1;
	private static float lock;
	private static long lastFrame;
	private static long nextBeep;
	/** Balises reçues du serveur (copie propre au client). */
	private static final int[][] beacons = new int[Planet.values().length][2];

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(PlanetSyncPayload.TYPE, (payload, context) -> context.client().execute(() -> {
			Planet[] planets = Planet.values();
			double[] c = payload.centers();
			int[] b = payload.beacons();
			for (int i = 0; i < planets.length; i++) {
				// Valeurs venues du réseau : on ignore ce qui n'est pas un nombre raisonnable.
				if (valid(c[i * 3]) && valid(c[i * 3 + 1]) && valid(c[i * 3 + 2])) {
					// En solo, le serveur intégré a déjà placé les mêmes objets : ne rien réécrire.
					if (context.client().getSingleplayerServer() == null) {
						planets[i].place(c[i * 3], c[i * 3 + 1], c[i * 3 + 2]);
					}
				}
				beacons[i][0] = b[i * 2];
				beacons[i][1] = b[i * 2 + 1];
			}
			discovered = payload.discovered();
		}));
		PlanetScanner.clientUse = player -> {
			tuned = tuned + 1 >= Planet.values().length ? -1 : tuned + 1;
			lock = 0.0F;
			beep(1.8F, 0.6F);
		};
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, "scanner"), new ScannerHud());
	}

	private static boolean valid(double value) {
		return Double.isFinite(value) && Math.abs(value) < 3.0E7;
	}

	private static boolean known(Planet planet) {
		return (discovered & 1 << planet.ordinal()) != 0;
	}

	private static Component name(Planet planet) {
		return known(planet) ? Component.literal(planet.gpsName) : text("unknown");
	}

	private static Component text(String key, Object... args) {
		return Component.translatable("hud." + SpaceCraftPlanets.MOD_ID + ".scanner." + key, args);
	}

	private static void beep(float pitch, float volume) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT.value(), pitch, volume));
	}

	/** Cap (degrés) d'une direction horizontale, comme le lacet de Minecraft. */
	private static double heading(double x, double z) {
		return Math.toDegrees(Math.atan2(-x, z));
	}

	private static double wrapDegrees(double d) {
		double r = ((d + 180.0) % 360.0 + 360.0) % 360.0;
		return r - 180.0;
	}

	private static double strength(double angle) {
		return Math.exp(-(angle / BEAM) * (angle / BEAM) * 2.0);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		long now = System.currentTimeMillis();
		float dt = Math.min(0.1F, (now - lastFrame) / 1000.0F);
		lastFrame = now;
		if (mc.level == null || mc.player == null || !PlanetScanner.holding(mc.player)) {
			lock = 0.0F;
			return;
		}
		int w = g.guiWidth();
		int bottom = g.guiHeight() - 100;
		Camera camera = mc.gameRenderer.mainCamera();
		Vector3fc f = camera.forwardVector();
		Vec3 cam = camera.position();
		double yaw = heading(f.x(), f.z());
		Planet here = Planet.byKey(mc.level.dimension());
		OptionalInt slice = ClientEarth.slice(mc.level);
		// Avant la découverte (moins de 2 s après l'arrivée), la position de la balise n'est pas encore connue.
		if (here != null && known(here)) {
			double dx = beacons[here.ordinal()][0] + 0.5 - cam.x;
			double dz = beacons[here.ordinal()][1] + 0.5 - cam.z;
			double rel = wrapDegrees(heading(dx, dz) - yaw);
			double s = strength(Math.abs(rel));
			int distance = (int) Math.hypot(dx, dz);
			compass(g, w);
			mark(g, w, rel, 0xFFE070, text("beacon"));
			panel(g, w, bottom, s, 0xFFE070, text("surface", distance), now);
			pulse(now, s, 1.3F);
			return;
		}
		if (slice.isEmpty()) {
			panel(g, w, bottom, 0.0, 0x808080, text("out_of_range"), now);
			return;
		}
		Vec3 from = new Vec3(cam.x, SpaceSlices.toGlobalY(slice.getAsInt(), cam.y), cam.z);
		compass(g, w);
		Planet best = null;
		double bestStrength = 0.0;
		double bestAngle = 180.0;
		double bestDistance = 0.0;
		for (Planet planet : Planet.values()) {
			if (tuned >= 0 && tuned != planet.ordinal()) {
				continue;
			}
			Vec3 to = planet.orbitCenter().subtract(from);
			double distance = to.length();
			double dot = (to.x * f.x() + to.y * f.y() + to.z * f.z()) / Math.max(1.0, distance);
			double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
			double s = strength(angle);
			// La boussole n'indique que les mondes déjà connus, et celui qu'on écoute exprès.
			if (known(planet) || tuned == planet.ordinal()) {
				mark(g, w, wrapDegrees(heading(to.x, to.z) - yaw), COLORS[planet.ordinal()], name(planet));
			}
			if (angle < bestAngle) {
				best = planet;
				bestAngle = angle;
				bestStrength = s;
				bestDistance = distance;
			}
		}
		if (best == null || bestStrength < 0.04) {
			panel(g, w, bottom, 0.0, 0x808080, tuned < 0 ? text("sweep")
				: text("listening", String.valueOf(Planet.values()[tuned].frequency)), now);
			lock = 0.0F;
			return;
		}
		int color = COLORS[best.ordinal()];
		panel(g, w, bottom, bestStrength, color,
			text("signal", String.valueOf(best.frequency), name(best), (int) Math.max(0.0, bestDistance - Planet.HALF_SIZE)), now);
		pulse(now, bestStrength, best.pitch);
		if (!known(best) && bestAngle < LOCK_ANGLE) {
			if (lockTarget != best.ordinal()) {
				lockTarget = best.ordinal();
				lock = 0.0F;
			}
			lock += dt;
			int cx = w / 2;
			int cy = g.guiHeight() / 2 + 16;
			g.fill(cx - 31, cy - 1, cx + 31, cy + 4, 0xC0000000);
			g.fill(cx - 30, cy, cx - 30 + (int) (60.0F * Math.min(1.0F, lock / LOCK_SECONDS)), cy + 3, 0xFF000000 | color);
			if (lock >= LOCK_SECONDS) {
				ClientPlayNetworking.send(new PlanetDiscoverPayload(best.ordinal()));
				// Nouvelle tentative seulement après un délai complet, le temps que le serveur réponde.
				lock = 0.0F;
			}
		} else {
			lock = 0.0F;
		}
	}

	private static void pulse(long now, double strength, float pitch) {
		if (strength < 0.08 || now < nextBeep) {
			return;
		}
		nextBeep = now + (long) (1400.0 - 1250.0 * strength);
		beep(pitch, (float) (0.15 + 0.45 * strength));
	}

	private static void compass(GuiGraphicsExtractor g, int w) {
		int cx = w / 2;
		g.fill(cx - 91, 22, cx + 91, 23, 0x80FFFFFF);
		g.fill(cx, 18, cx + 1, 27, 0xFFFFFFFF);
	}

	/** Repère sur la boussole : ±90° affichés, au-delà il reste collé au bord. */
	private static void mark(GuiGraphicsExtractor g, int w, double relative, int color, Component label) {
		Minecraft mc = Minecraft.getInstance();
		int x = w / 2 + (int) Math.max(-90.0, Math.min(90.0, relative));
		g.fill(x - 1, 19, x + 2, 26, 0xFF000000 | color);
		if (Math.abs(relative) < 30.0) {
			g.text(mc.font, label, x - mc.font.width(label) / 2, 29, 0xFF000000 | color, true);
		}
	}

	/** Oscilloscope et texte au-dessus de la barre d'inventaire. */
	private static void panel(GuiGraphicsExtractor g, int w, int y, double strength, int color, Component line, long now) {
		Minecraft mc = Minecraft.getInstance();
		int cx = w / 2;
		int half = Math.max(92, mc.font.width(line) / 2 + 6);
		g.fill(cx - half, y - 14, cx + half, y + 24, 0x90000000);
		double t = (now % 100_000L) / 1000.0;
		for (int i = -30; i <= 30; i++) {
			double envelope = 1.0 - Math.abs(i) / 32.0;
			double wave = Math.abs(Math.sin(i * 0.55 + t * 9.0) * Math.sin(i * 0.19 - t * 4.0));
			int height = 1 + (int) (11.0 * strength * envelope * wave + (strength < 0.05 ? Math.abs(Math.sin(i * 7.3 + t * 30.0)) * 1.5 : 0.0));
			g.fill(cx + i * 3, y - height, cx + i * 3 + 2, y + height, 0xFF000000 | color);
		}
		g.text(mc.font, line, cx - mc.font.width(line) / 2, y + 14, 0xFFFFFFFF, true);
	}
}
