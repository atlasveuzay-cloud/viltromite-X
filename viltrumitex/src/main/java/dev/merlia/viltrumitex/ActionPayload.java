package dev.merlia.viltrumitex;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** One packet for everything: the id says which key/menu button was used. */
public record ActionPayload(int action) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ActionPayload> TYPE = new CustomPacketPayload.Type<>(ViltrumiteX.id("action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC =
			StreamCodec.composite(ByteBufCodecs.INT, ActionPayload::action, ActionPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
