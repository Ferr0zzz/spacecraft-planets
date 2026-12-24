// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Phénomène météo en cours sur la planète du joueur (-1 : calme), avec son intensité (0 à 100), envoyé deux fois par seconde. */
public record PlanetWeatherPayload(int event, int intensity) implements CustomPacketPayload {
	public static final Type<PlanetWeatherPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, "planet_weather"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlanetWeatherPayload> CODEC = CustomPacketPayload.codec(
		(payload, buf) -> {
			buf.writeVarInt(payload.event + 1);
			buf.writeVarInt(payload.intensity);
		}, buf -> new PlanetWeatherPayload(buf.readVarInt() - 1, buf.readVarInt()));

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
