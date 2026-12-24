// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Carte d'une planète (indices de biomes sur les 6 faces du cube, compressés) envoyée au client. */
public record PlanetMapPayload(int planet, int[] palette, byte[] compressed) implements CustomPacketPayload {
	public static final Type<PlanetMapPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, "planet_map"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlanetMapPayload> CODEC = CustomPacketPayload.codec(PlanetMapPayload::write, PlanetMapPayload::read);

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	private void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(planet);
		buf.writeVarInt(palette.length);
		for (int color : palette) {
			buf.writeInt(color);
		}
		buf.writeByteArray(compressed);
	}

	private static PlanetMapPayload read(RegistryFriendlyByteBuf buf) {
		int planet = buf.readVarInt();
		int n = buf.readVarInt();
		if (n <= 0 || n > 256) {
			throw new io.netty.handler.codec.DecoderException("Palette invalide : " + n);
		}
		int[] palette = new int[n];
		for (int i = 0; i < n; i++) {
			palette[i] = buf.readInt();
		}
		return new PlanetMapPayload(planet, palette, buf.readByteArray(1_000_000));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
