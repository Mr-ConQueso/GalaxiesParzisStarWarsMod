package dev.pswg.gadgets;

import dev.pswg.GalaxiesConfig;
import dev.pswg.gadgets.client.SonicAudio;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

record SonicBlast() implements CustomPacketPayload
{
	private static final SonicBlast INSTANCE = new SonicBlast();
	private static final Type<SonicBlast> TYPE = new Type<>(Demolitions.id("sonic_blast"));
	private static final StreamCodec<FriendlyByteBuf, SonicBlast> STREAM = StreamCodec.unit(INSTANCE);

	static void register(RegisterPayloadHandlersEvent event)
	{
		event.registrar("1").playToClient(TYPE, STREAM, (payload, context) -> SonicAudio.start());
	}

	static void send(ServerLevel level, Vec3 position)
	{
		double radius = GalaxiesConfig.SONIC_MUFFLE_RADIUS.getAsDouble();
		if (radius > 0)
			PacketDistributor.sendToPlayersNear(level, null, position.x, position.y, position.z, radius, INSTANCE);
	}

	@Override
	public Type<SonicBlast> type()
	{
		return TYPE;
	}
}
