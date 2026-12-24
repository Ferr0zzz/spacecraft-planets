// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Objets utilisables : radar météo et totem des tempêtes. */
final class PlanetGadgets {
	private PlanetGadgets() {
	}

	private static String key(String suffix) {
		return "message." + SpaceCraftPlanets.MOD_ID + "." + suffix;
	}

	/** Clic droit : météo en cours sur la planète et temps restant avant le prochain changement. */
	static final class Radar extends Item {
		Radar(Item.Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (player instanceof ServerPlayer p) {
				Planet planet = Planet.byKey(level.dimension());
				if (planet == null) {
					p.sendOverlayMessage(Component.translatable(key("radar.no_planet")));
				} else {
					PlanetWeather.Event event = PlanetWeather.current(planet);
					int seconds = PlanetWeather.secondsLeft(planet, p.level().getServer().getTickCount());
					Component name = Component.translatable(event == null ? key("radar.calm")
						: "weather." + SpaceCraftPlanets.MOD_ID + "." + planet.id + "." + event.id + ".name");
					p.sendOverlayMessage(Component.translatable(key("radar.report"), name, seconds / 60, seconds % 60));
				}
			}
			return InteractionResult.SUCCESS;
		}
	}

	static void reset() {
		Totem.LAST.clear();
	}

	/** Clic droit sur une planète : déclenche une tempête et fait surgir le titan. */
	static final class Totem extends Item {
		/** Un totem toutes les 5 minutes par planète, pour qu'un joueur ne puisse pas noyer les autres sous les tempêtes. */
		private static final int COOLDOWN = 20 * 60 * 5;
		private static final java.util.Map<Planet, Integer> LAST = new java.util.EnumMap<>(Planet.class);

		Totem(Item.Properties properties) {
			super(properties);
		}

		@Override
		public InteractionResult use(Level level, Player player, InteractionHand hand) {
			if (player instanceof ServerPlayer p) {
				Planet planet = Planet.byKey(level.dimension());
				ServerLevel server = p.level();
				ItemStack stack = p.getItemInHand(hand);
				int now = server.getServer().getTickCount();
				Integer last = planet == null ? null : LAST.get(planet);
				if (last != null && now - last < COOLDOWN) {
					p.sendOverlayMessage(Component.translatable(key("totem.cooldown"), (COOLDOWN - (now - last)) / 20));
				} else if (planet != null && PlanetTitans.summon(server, planet, p)) {
					LAST.put(planet, now);
					PlanetWeather.forceStorm(server.getServer(), planet);
					if (!p.isCreative()) {
						stack.shrink(1);
					}
				} else {
					p.sendOverlayMessage(Component.translatable(key("totem.fail")));
				}
			}
			return InteractionResult.SUCCESS;
		}
	}
}
