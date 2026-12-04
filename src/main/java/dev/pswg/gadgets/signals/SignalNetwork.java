package dev.pswg.gadgets.signals;

import dev.pswg.Galaxies;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public final class SignalNetwork
{
	public static final int MAX_TEXT = 160;
	public static final UUID NO_CONTACT = new UUID(0, 0);

	private static final StreamCodec<FriendlyByteBuf, Radio.Contact> CONTACT = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, Radio.Contact::id, ByteBufCodecs.stringUtf8(16), Radio.Contact::name, Radio.Contact::new);
	private static final StreamCodec<FriendlyByteBuf, ReceivedPing> PING = StreamCodec.composite(
			ByteBufCodecs.stringUtf8(16), ReceivedPing::sender, GlobalPos.STREAM_CODEC, ReceivedPing::position, ReceivedPing::new);
	private static Consumer<Contacts> receiveContacts = packet -> {};
	private static Consumer<Waypoints> receiveWaypoints = packet -> {};
	private static Consumer<Pulse> receivePulse = packet -> {};

	private SignalNetwork() {}

	public static void client(Consumer<Contacts> contacts, Consumer<Waypoints> waypoints, Consumer<Pulse> pulse)
	{
		receiveContacts = contacts;
		receiveWaypoints = waypoints;
		receivePulse = pulse;
	}

	static void register(RegisterPayloadHandlersEvent event)
	{
		event.registrar("1")
				.playToServer(Action.TYPE, Action.STREAM, (packet, context) -> {
					if (context.player() instanceof ServerPlayer player)
						Radio.action(player, packet);
				})
				.playToClient(Contacts.TYPE, Contacts.STREAM, (packet, context) -> receiveContacts.accept(packet))
				.playToClient(Waypoints.TYPE, Waypoints.STREAM, (packet, context) -> receiveWaypoints.accept(packet))
				.playToClient(Pulse.TYPE, Pulse.STREAM, (packet, context) -> receivePulse.accept(packet));
	}

	public enum Operation { ACCEPT, REMOVE, TEXT, PING, SAVE_WAYPOINT, CLEAR_WAYPOINT }

	public record Action(int menu, Operation operation, UUID contact, String text) implements CustomPacketPayload
	{
		private static final Type<Action> TYPE = new Type<>(Galaxies.id("commlink_action"));
		private static final StreamCodec<FriendlyByteBuf, Action> STREAM = StreamCodec.of((buf, value) -> {
			buf.writeVarInt(value.menu());
			buf.writeEnum(value.operation());
			buf.writeUUID(value.contact());
			buf.writeUtf(value.text(), MAX_TEXT);
		}, buf -> new Action(buf.readVarInt(), buf.readEnum(Operation.class), buf.readUUID(), buf.readUtf(MAX_TEXT)));

		@Override public Type<Action> type() { return TYPE; }
	}

	public record Contacts(int menu, List<Radio.Contact> entries, Optional<Radio.Contact> invite) implements CustomPacketPayload
	{
		private static final Type<Contacts> TYPE = new Type<>(Galaxies.id("commlink_contacts"));
		private static final StreamCodec<FriendlyByteBuf, Contacts> STREAM = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Contacts::menu, CONTACT.apply(ByteBufCodecs.list(Radio.MAX_CONTACTS)), Contacts::entries,
				CONTACT.apply(ByteBufCodecs::optional), Contacts::invite, Contacts::new);

		@Override public Type<Contacts> type() { return TYPE; }
	}

	public record ReceivedPing(String sender, GlobalPos position) {}

	public record Waypoints(Optional<GlobalPos> personal, Optional<ReceivedPing> received) implements CustomPacketPayload
	{
		private static final Type<Waypoints> TYPE = new Type<>(Galaxies.id("commlink_waypoints"));
		private static final StreamCodec<FriendlyByteBuf, Waypoints> STREAM = StreamCodec.composite(
				GlobalPos.STREAM_CODEC.apply(ByteBufCodecs::optional), Waypoints::personal,
				PING.apply(ByteBufCodecs::optional), Waypoints::received, Waypoints::new);

		@Override public Type<Waypoints> type() { return TYPE; }
	}

	public record Pulse(int bearing, int proximity, int elevation) implements CustomPacketPayload
	{
		private static final Type<Pulse> TYPE = new Type<>(Galaxies.id("fob_pulse"));
		private static final StreamCodec<FriendlyByteBuf, Pulse> STREAM = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Pulse::bearing, ByteBufCodecs.VAR_INT, Pulse::proximity, ByteBufCodecs.VAR_INT, Pulse::elevation, Pulse::new);

		@Override public Type<Pulse> type() { return TYPE; }
	}
}
