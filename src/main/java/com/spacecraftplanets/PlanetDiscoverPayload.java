// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Le client signale que son scanner a verrouillé le signal d'une planète. */
public record PlanetDiscoverPayload(int planet) implements CustomPacketPayload {
	public static final Type<PlanetDiscoverPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, "planet_discover"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlanetDiscoverPayload> CODEC =
		CustomPacketPayload.codec(PlanetDiscoverPayload::write, PlanetDiscoverPayload::read);

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(TYPE, CODEC);
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(planet);
	}

	private static PlanetDiscoverPayload read(RegistryFriendlyByteBuf buf) {
		return new PlanetDiscoverPayload(buf.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
