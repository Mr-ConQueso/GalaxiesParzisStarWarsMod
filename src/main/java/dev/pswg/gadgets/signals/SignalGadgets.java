package dev.pswg.gadgets.signals;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.pswg.Galaxies;
import dev.pswg.container.GalaxiesItems;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.IContainerFactory;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SignalGadgets
{
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister.DataComponents COMPONENTS =
			DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Galaxies.MODID);
	private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Galaxies.MODID);
	private static final TagKey<EntityType<?>> TRACKABLE = TagKey.create(Registries.ENTITY_TYPE, Galaxies.id("fob_trackable"));
	public static final String CACHE_MARKER = "pswg_salvage_signal";

	public static final Supplier<Item> COMMLINK = ITEMS.register("c1_personal_commlink", Commlink::new);
	public static final Supplier<Item> READER = ITEMS.register("commtech_reader", Reader::new);
	public static final Supplier<Item> FOB = ITEMS.register("tracking_fob", Fob::new);
	public static final Supplier<Item> CHIP = ITEMS.register("commtech_chip", Chip::new);
	public static final Supplier<MenuType<SignalMenu>> MENU = MENUS.register("signal_gadget",
			() -> new MenuType<>((IContainerFactory<SignalMenu>) SignalMenu::new, FeatureFlags.DEFAULT_FLAGS));

	public record Signature(Either<GlobalPos, UUID> target)
	{
		static final Codec<Signature> CODEC = Codec.xor(GlobalPos.CODEC, UUIDUtil.CODEC).xmap(Signature::new, Signature::target);

		public boolean cache() { return target.left().isPresent(); }
	}

	public record Recording(Signature signature, boolean decoded)
	{
		static final Codec<Recording> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				Signature.CODEC.fieldOf("signature").forGetter(Recording::signature),
				Codec.BOOL.optionalFieldOf("decoded", false).forGetter(Recording::decoded)
		).apply(instance, Recording::new));

		public Component title()
		{
			return Component.translatable(signature.cache() ? "screen.pswg.signals.imperial_log" : "screen.pswg.signals.creature_log");
		}
	}

	public static final Supplier<DataComponentType<Recording>> RECORDING = COMPONENTS.registerComponentType("commtech_recording",
			builder -> builder.persistent(Recording.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Recording.CODEC)));
	public static final Supplier<DataComponentType<Signature>> BINDING = COMPONENTS.registerComponentType("fob_signature",
			builder -> builder.persistent(Signature.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Signature.CODEC)));

	private SignalGadgets() {}

	public static void register(IEventBus bus)
	{
		ITEMS.register(bus);
		COMPONENTS.register(bus);
		MENUS.register(bus);
		Radio.register(bus);
		bus.addListener(SignalNetwork::register);
		bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if (event.getTabKey().equals(GalaxiesItems.ITEMS_TAB))
				ITEMS.getEntries().forEach(item -> event.accept(item.get()));
		});
		NeoForge.EVENT_BUS.addListener(SignalGadgets::interactEntity);
	}

	public static ItemStack imperialLog(GlobalPos cache)
	{
		var chip = new ItemStack(CHIP.get());
		chip.set(RECORDING.get(), new Recording(new Signature(Either.left(cache)), false));
		return chip;
	}

	static boolean canUse(Player player)
	{
		return player.isAlive() && !player.isSpectator() && !player.isSleeping();
	}

	static InteractionHand other(InteractionHand hand)
	{
		return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
	}

	private static void interactEntity(PlayerInteractEvent.EntityInteract event)
	{
		var player = event.getEntity();
		if (!canUse(player) || !player.canInteractWithEntity(event.getTarget(), 0) || !player.hasLineOfSight(event.getTarget()))
			return;

		var held = event.getItemStack();
		var hand = event.getHand();
		var other = player.getItemInHand(other(hand));
		if (held.is(READER.get()) && player.isShiftKeyDown() && other.is(CHIP.get()) && !other.has(RECORDING.get())
				&& event.getTarget() instanceof LivingEntity mob && !(mob instanceof Player) && mob.isAlive() && mob.getType().is(TRACKABLE))
		{
			if (player instanceof ServerPlayer)
				scan(player, other(hand), mob);
		}
		else if (held.is(COMMLINK.get()) && event.getTarget() instanceof Player recipient && Radio.holdsCommlink(recipient))
		{
			if (player instanceof ServerPlayer sender && recipient instanceof ServerPlayer receiver)
				Radio.offer(sender, receiver);
		}
		else
			return;

		event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
		event.setCanceled(true);
	}

	public static boolean scan(Player player, InteractionHand chipHand, LivingEntity mob)
	{
		var chip = player.getItemInHand(chipHand);
		if (player.level().isClientSide || !canUse(player) || !player.isShiftKeyDown()
				|| !player.getItemInHand(other(chipHand)).is(READER.get()) || !chip.is(CHIP.get()) || chip.has(RECORDING.get())
				|| player.level() != mob.level() || !player.canInteractWithEntity(mob, 0) || !player.hasLineOfSight(mob)
				|| mob instanceof Player || !mob.isAlive() || !mob.getType().is(TRACKABLE))
			return false;
		editOne(player, chipHand, chipToRecord -> chipToRecord.set(RECORDING.get(),
				new Recording(new Signature(Either.right(mob.getUUID())), true)));
		player.displayClientMessage(Component.translatable("message.pswg.signals.recorded"), true);
		return true;
	}

	static ItemStack editOne(Player player, InteractionHand hand, Consumer<ItemStack> edit)
	{
		var held = player.getItemInHand(hand);
		if (held.getCount() <= 1)
		{
			edit.accept(held);
			return held;
		}
		var one = held.split(1);
		edit.accept(one);
		player.setItemInHand(hand, one);
		player.getInventory().placeItemBackInInventory(held);
		return one;
	}

	public static Optional<Vec3> resolve(ServerPlayer player, Signature signature)
	{
		var level = player.serverLevel();
		return signature.target().<Optional<Vec3>>map(cache -> {
			if (!cache.dimension().equals(level.dimension()) || !level.hasChunkAt(cache.pos()))
				return Optional.empty();
			var blockEntity = level.getBlockEntity(cache.pos());
			return blockEntity != null && blockEntity.getPersistentData().getBoolean(CACHE_MARKER)
					? Optional.of(Vec3.atCenterOf(cache.pos())) : Optional.empty();
		}, uuid -> {
			var entity = level.getEntity(uuid);
			return entity instanceof LivingEntity mob && !(mob instanceof Player) && mob.isAlive() && mob.getType().is(TRACKABLE)
					? Optional.of(mob.getBoundingBox().getCenter()) : Optional.empty();
		}).filter(point -> point.distanceToSqr(player.position()) <= 128D * 128D);
	}

	private static void pulse(ServerPlayer player, ItemStack stack)
	{
		var signature = stack.get(BINDING.get());
		var point = signature == null ? Optional.<Vec3>empty() : resolve(player, signature);
		var pulse = point.map(target -> {
			var offset = target.subtract(player.position());
			double distance = offset.length();
			int bearing = Math.floorMod(Mth.floor(Math.toDegrees(Mth.atan2(-offset.x, offset.z)) / 22.5 + 0.5), 16);
			int proximity = distance <= 4 ? 3 : distance <= 16 ? 2 : distance <= 48 ? 1 : 0;
			int elevation = offset.y > 2 ? 1 : offset.y < -2 ? -1 : 0;
			return new SignalNetwork.Pulse(bearing, proximity, elevation);
		}).orElseGet(() -> new SignalNetwork.Pulse(0, -1, 0));
		PacketDistributor.sendToPlayer(player, pulse);
	}

	private static final class Commlink extends Item
	{
		private Commlink() { super(new Properties().stacksTo(1)); }

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
		{
			if (!canUse(player))
				return InteractionResultHolder.pass(player.getItemInHand(hand));
			if (player instanceof ServerPlayer server)
				SignalMenu.open(server, hand, false);
			return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
		}
	}

	private static final class Reader extends Item
	{
		private Reader() { super(new Properties().stacksTo(1)); }

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
		{
			if (!canUse(player))
				return InteractionResultHolder.pass(player.getItemInHand(hand));
			if (player instanceof ServerPlayer server)
				SignalMenu.open(server, hand, true);
			return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
		}
	}

	private static final class Fob extends Item
	{
		private Fob() { super(new Properties().stacksTo(1)); }

		@Override
		public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
		{
			var stack = player.getItemInHand(hand);
			if (!canUse(player))
				return InteractionResultHolder.pass(stack);
			var other = player.getItemInHand(other(hand));
			var recording = other.get(RECORDING.get());
			if (other.is(CHIP.get()) && recording != null && recording.decoded())
			{
				if (!level.isClientSide)
				{
					stack = editOne(player, hand, fob -> fob.set(BINDING.get(), recording.signature()));
					player.displayClientMessage(Component.translatable("message.pswg.signals.bound"), true);
				}
				return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
			}
			if (player.isShiftKeyDown() && other.isEmpty())
			{
				if (!level.isClientSide && stack.has(BINDING.get()))
				{
					stack = editOne(player, hand, fob -> fob.remove(BINDING.get()));
					player.displayClientMessage(Component.translatable("message.pswg.signals.cleared"), true);
				}
				return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
			}

			player.startUsingItem(hand);
			return InteractionResultHolder.consume(stack);
		}

		@Override
		public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

		@Override
		public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining)
		{
			if (user instanceof ServerPlayer player && remaining % 5 == 0)
				pulse(player, stack);
		}

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
		{
			tooltip.add(Component.translatable(stack.has(BINDING.get()) ? "tooltip.pswg.signals.bound" : "tooltip.pswg.signals.unbound"));
		}
	}

	private static final class Chip extends Item
	{
		private Chip() { super(new Properties()); }

		@Override
		public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
		{
			var recording = stack.get(RECORDING.get());
			if (recording != null)
				tooltip.add(recording.decoded() ? recording.title() : Component.translatable("tooltip.pswg.signals.encoded"));
		}
	}
}
