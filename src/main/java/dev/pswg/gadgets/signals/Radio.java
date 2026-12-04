package dev.pswg.gadgets.signals;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.pswg.Galaxies;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

public final class Radio
{
	static final int MAX_CONTACTS = 16;
	private static final int INVITE_TICKS = 30 * 20;
	private static final int PING_TICKS = 60 * 20;

	private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
			DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Galaxies.MODID);
	private static final Supplier<AttachmentType<Settings>> SETTINGS = ATTACHMENTS.register("commlink",
			() -> AttachmentType.builder(() -> new Settings(List.of(), Optional.empty())).serialize(Settings.CODEC).copyOnDeath().build());
	private static final Supplier<AttachmentType<Session>> SESSION = ATTACHMENTS.register("commlink_session",
			() -> AttachmentType.builder(Session::new).build());

	private Radio() {}

	public record Contact(UUID id, String name)
	{
		static final Codec<Contact> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				UUIDUtil.CODEC.fieldOf("id").forGetter(Contact::id),
				Codec.STRING.fieldOf("name").forGetter(Contact::name)
		).apply(instance, Contact::new));

		static Contact of(ServerPlayer player) { return new Contact(player.getUUID(), player.getGameProfile().getName()); }
	}

	record Settings(List<Contact> contacts, Optional<GlobalPos> personal)
	{
		static final Codec<Settings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Contact.CODEC.listOf(0, MAX_CONTACTS).optionalFieldOf("contacts", List.of()).forGetter(Settings::contacts),
				GlobalPos.CODEC.optionalFieldOf("personal").forGetter(Settings::personal)
		).apply(instance, Settings::new));
	}

	private record Invite(Contact sender, long expires) {}
	private record Ping(Contact sender, GlobalPos position, long expires) {}

	private static final class Session
	{
		private Invite invite;
		private Ping ping;
		private long nextSend;
		private long nextOffer;
	}

	static void register(IEventBus bus)
	{
		ATTACHMENTS.register(bus);
		var events = NeoForge.EVENT_BUS;
		events.addListener(Radio::joined);
		events.addListener(Radio::respawned);
		events.addListener(Radio::tick);
	}

	private static long time(ServerPlayer player) { return player.server.overworld().getGameTime(); }

	private static GlobalPos position(ServerPlayer player) { return GlobalPos.of(player.level().dimension(), player.blockPosition()); }

	public static boolean holdsCommlink(Player player)
	{
		return player.getMainHandItem().is(SignalGadgets.COMMLINK.get()) || player.getOffhandItem().is(SignalGadgets.COMMLINK.get());
	}

	public static boolean carriesCommlink(Player player)
	{
		return holdsCommlink(player) || player.getInventory().items.stream().anyMatch(stack -> stack.is(SignalGadgets.COMMLINK.get()));
	}

	private static boolean inReach(ServerPlayer from, ServerPlayer to)
	{
		return from != to && SignalGadgets.canUse(from) && SignalGadgets.canUse(to) && from.level() == to.level()
				&& from.canInteractWithEntity(to, 0) && from.hasLineOfSight(to) && holdsCommlink(from) && holdsCommlink(to);
	}

	private static boolean hasContact(ServerPlayer player, UUID contact)
	{
		return player.getData(SETTINGS).contacts().stream().anyMatch(entry -> entry.id().equals(contact));
	}

	public static boolean paired(ServerPlayer first, ServerPlayer second)
	{
		return hasContact(first, second.getUUID()) && hasContact(second, first.getUUID());
	}

	public static boolean offer(ServerPlayer sender, ServerPlayer receiver)
	{
		if (!inReach(sender, receiver) || paired(sender, receiver))
			return false;
		var session = sender.getData(SESSION);
		long now = time(sender);
		if (now < session.nextOffer)
			return false;
		session.nextOffer = now + 40;
		var invite = new Invite(Contact.of(sender), now + INVITE_TICKS);
		receiver.getData(SESSION).invite = invite;
		receiver.sendSystemMessage(Component.translatable("message.pswg.signals.invite", sender.getDisplayName()));
		sender.displayClientMessage(Component.translatable("message.pswg.signals.invite_sent", receiver.getDisplayName()), true);
		sendContacts(receiver);
		return true;
	}

	public static boolean accept(ServerPlayer receiver, ServerPlayer sender)
	{
		var session = receiver.getData(SESSION);
		var invite = session.invite;
		if (invite == null || !invite.sender().id().equals(sender.getUUID()) || invite.expires() <= time(receiver)
				|| !inReach(receiver, sender) || !canAdd(receiver, sender) || !canAdd(sender, receiver))
			return false;
		session.invite = null;
		add(receiver, sender);
		add(sender, receiver);
		sendContacts(receiver);
		sendContacts(sender);
		receiver.displayClientMessage(Component.translatable("message.pswg.signals.paired", sender.getDisplayName()), true);
		sender.displayClientMessage(Component.translatable("message.pswg.signals.paired", receiver.getDisplayName()), true);
		return true;
	}

	private static boolean canAdd(ServerPlayer player, ServerPlayer other)
	{
		return hasContact(player, other.getUUID()) || player.getData(SETTINGS).contacts().size() < MAX_CONTACTS;
	}

	private static void add(ServerPlayer player, ServerPlayer other)
	{
		var settings = player.getData(SETTINGS);
		var contacts = new ArrayList<>(settings.contacts());
		contacts.removeIf(contact -> contact.id().equals(other.getUUID()));
		contacts.add(Contact.of(other));
		player.setData(SETTINGS, new Settings(List.copyOf(contacts), settings.personal()));
	}

	public static void remove(ServerPlayer player, UUID contact)
	{
		var settings = player.getData(SETTINGS);
		var contacts = settings.contacts().stream().filter(entry -> !entry.id().equals(contact)).toList();
		player.setData(SETTINGS, new Settings(contacts, settings.personal()));
		var session = player.getData(SESSION);
		if (session.ping != null && session.ping.sender().id().equals(contact))
		{
			session.ping = null;
			sendWaypoints(player);
		}
		sendContacts(player);
	}

	static void action(ServerPlayer player, SignalNetwork.Action request)
	{
		if (!(player.containerMenu instanceof SignalMenu menu) || menu.reader() || menu.containerId != request.menu()
				|| !menu.stillValid(player))
			return;
		var other = player.server.getPlayerList().getPlayer(request.contact());
		switch (request.operation())
		{
			case ACCEPT -> {
				if (other == null || !accept(player, other))
					player.displayClientMessage(Component.translatable("message.pswg.signals.pair_unavailable"), true);
			}
			case REMOVE -> {
				if (hasContact(player, request.contact()))
				{
					remove(player, request.contact());
					if (other != null)
						remove(other, player.getUUID());
				}
			}
			case TEXT, PING -> transmit(player, other, request);
			case SAVE_WAYPOINT -> saveWaypoint(player, Optional.of(position(player)));
			case CLEAR_WAYPOINT -> saveWaypoint(player, Optional.empty());
		}
	}

	private static boolean canTransmit(ServerPlayer from, ServerPlayer to)
	{
		return to != null && SignalGadgets.canUse(from) && SignalGadgets.canUse(to)
				&& carriesCommlink(from) && carriesCommlink(to) && paired(from, to);
	}

	private static void transmit(ServerPlayer sender, ServerPlayer receiver, SignalNetwork.Action request)
	{
		if (!canTransmit(sender, receiver))
		{
			sender.displayClientMessage(Component.translatable("message.pswg.signals.radio_unavailable"), true);
			return;
		}
		long now = time(sender);
		var session = sender.getData(SESSION);
		if (now < session.nextSend)
			return;

		if (request.operation() == SignalNetwork.Operation.PING)
		{
			session.nextSend = now + 20;
			receiver.getData(SESSION).ping = new Ping(Contact.of(sender), position(sender), now + PING_TICKS);
			sendWaypoints(receiver);
			receiver.sendSystemMessage(Component.translatable("message.pswg.signals.ping_received", sender.getDisplayName()));
			sender.displayClientMessage(Component.translatable("message.pswg.signals.ping_sent", receiver.getDisplayName()), true);
			return;
		}

		var text = StringUtil.filterText(request.text()).strip();
		if (text.isEmpty())
			return;
		session.nextSend = now + 20;
		sender.getTextFilter().processStreamMessage(text).thenAccept(filtered -> sender.server.execute(() -> {
			var online = sender.server.getPlayerList();
			if (online.getPlayer(sender.getUUID()) != sender || online.getPlayer(receiver.getUUID()) != receiver
					|| !canTransmit(sender, receiver))
				return;
			var visible = sender.shouldFilterMessageTo(receiver) ? filtered.filteredOrEmpty() : filtered.raw();
			if (!visible.isBlank())
			{
				receiver.sendSystemMessage(Component.translatable("message.pswg.signals.radio_text", sender.getDisplayName(), visible));
				sender.sendSystemMessage(Component.translatable("message.pswg.signals.radio_sent", receiver.getDisplayName(),
						sender.isTextFilteringEnabled() ? filtered.filteredOrEmpty() : filtered.raw()));
			}
		})).exceptionally(error -> {
			Galaxies.LOGGER.warn("Commlink message filtering failed", error);
			return null;
		});
	}

	public static void saveWaypoint(ServerPlayer player, Optional<GlobalPos> waypoint)
	{
		var settings = player.getData(SETTINGS);
		player.setData(SETTINGS, new Settings(settings.contacts(), waypoint));
		sendWaypoints(player);
	}

	public static Optional<GlobalPos> personalWaypoint(ServerPlayer player)
	{
		return player.getData(SETTINGS).personal();
	}

	static void sendContacts(ServerPlayer player)
	{
		if (!player.connection.isAcceptingMessages() || !(player.containerMenu instanceof SignalMenu menu) || menu.reader())
			return;
		var invite = player.getData(SESSION).invite;
		var sender = invite != null && invite.expires() > time(player) ? Optional.of(invite.sender()) : Optional.<Contact>empty();
		PacketDistributor.sendToPlayer(player, new SignalNetwork.Contacts(menu.containerId, player.getData(SETTINGS).contacts(), sender));
	}

	private static void sendWaypoints(ServerPlayer player)
	{
		if (!player.connection.isAcceptingMessages())
			return;
		var ping = player.getData(SESSION).ping;
		var received = ping == null || ping.expires() <= time(player) ? Optional.<SignalNetwork.ReceivedPing>empty()
				: Optional.of(new SignalNetwork.ReceivedPing(ping.sender().name(), ping.position()));
		PacketDistributor.sendToPlayer(player, new SignalNetwork.Waypoints(personalWaypoint(player), received));
	}

	private static void joined(PlayerEvent.PlayerLoggedInEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player && player.hasData(SETTINGS))
			sendWaypoints(player);
	}

	private static void respawned(PlayerEvent.PlayerRespawnEvent event)
	{
		if (event.getEntity() instanceof ServerPlayer player && player.hasData(SETTINGS))
			sendWaypoints(player);
	}

	private static void tick(PlayerTickEvent.Post event)
	{
		if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(SESSION))
			return;
		var session = player.getData(SESSION);
		long now = time(player);
		if (session.invite != null && session.invite.expires() <= now)
		{
			session.invite = null;
			sendContacts(player);
		}
		if (session.ping != null && session.ping.expires() <= now)
		{
			session.ping = null;
			sendWaypoints(player);
		}
	}
}
