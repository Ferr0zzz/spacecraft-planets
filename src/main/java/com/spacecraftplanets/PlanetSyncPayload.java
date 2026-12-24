// SpaceCraft Planets - addon créé par Feroz. Nécessite le mod SpaceCraft (par Oxilac), non inclus.
package com.spacecraftplanets;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Positions des planètes et des balises de ce monde, et planètes découvertes par le joueur (un bit chacune). */
public record PlanetSyncPayload(double[] centers, int[] beacons, int discovered) implements CustomPacketPayload {
	public static final Type<PlanetSyncPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(SpaceCraftPlanets.MOD_ID, "planet_sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, PlanetSyncPayload> CODEC =
		CustomPacketPayload.codec(PlanetSyncPayload::write, PlanetSyncPayload::read);

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	private void write(RegistryFriendlyByteBuf buf) {
		for (double c : centers) {
			buf.writeDouble(c);
		}
		for (int b : beacons) {
			buf.writeInt(b);
		}
		buf.writeVarInt(discovered);
	}

	private static PlanetSyncPayload read(RegistryFriendlyByteBuf buf) {
		double[] centers = new double[Planet.values().length * 3];
		for (int i = 0; i < centers.length; i++) {
			centers[i] = buf.readDouble();
		}
		int[] beacons = new int[Planet.values().length * 2];
		for (int i = 0; i < beacons.length; i++) {
			beacons[i] = buf.readInt();
		}
		return new PlanetSyncPayload(centers, beacons, buf.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
