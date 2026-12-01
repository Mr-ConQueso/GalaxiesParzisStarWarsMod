package dev.pswg.vehicles;

import com.mojang.serialization.Codec;
import dev.pswg.Galaxies;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class Vehicles
{
	private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Galaxies.MODID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Galaxies.MODID);
	private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Galaxies.MODID);
	private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Galaxies.MODID);
	private static final Map<Kind, Supplier<EntityType<Ship>>> TYPES = new EnumMap<>(Kind.class);
	private static final Map<Kind, DeferredItem<Item>> SPAWNERS = new EnumMap<>(Kind.class);

	public static final Supplier<SoundEvent> ENGINE = SOUNDS.register("ship.exterior.xwingt65b",
			() -> SoundEvent.createVariableRangeEvent(Galaxies.id("ship.exterior.xwingt65b")));
	public static final Supplier<SoundEvent> CANNON = SOUNDS.register("ship.blaster.fire.xwingt65b",
			() -> SoundEvent.createVariableRangeEvent(Galaxies.id("ship.blaster.fire.xwingt65b")));
	public static final Supplier<DataComponentType<String>> LIVERY = COMPONENTS.registerComponentType("vehicle_livery",
			builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

	static
	{
		for (Kind kind : Kind.values())
		{
			TYPES.put(kind, ENTITIES.register(kind.id, () -> EntityType.Builder.<Ship>of((type, level) -> new Ship(type, level, kind), MobCategory.MISC)
					.sized(kind.width, kind.height).eyeHeight(kind.height - 0.2F)
					.clientTrackingRange(8).updateInterval(1).build(Galaxies.id(kind.id).toString())));
			SPAWNERS.put(kind, ITEMS.register("spawn_" + kind.id, () -> new Spawner(kind)));
		}
		TABS.register("vehicles", () -> CreativeModeTab.builder()
				.title(Component.translatable("itemGroup.pswg.vehicles")).icon(() -> spawner(Kind.X_WING).toStack())
				.displayItems((params, out) -> {
					for (Kind kind : Kind.values())
					{
						out.accept(spawner(kind));
						kind.liveries.forEach(livery -> out.accept(spawnerStack(kind, livery)));
					}
				}).build());
	}

	private Vehicles() {}

	public static void register(IEventBus bus)
	{
		ENTITIES.register(bus);
		ITEMS.register(bus);
		TABS.register(bus);
		SOUNDS.register(bus);
		COMPONENTS.register(bus);
		bus.addListener(VehicleNetwork::register);
	}

	public static EntityType<Ship> type(Kind kind) { return TYPES.get(kind).get(); }
	public static DeferredItem<Item> spawner(Kind kind) { return SPAWNERS.get(kind); }

	static ItemStack spawnerStack(Kind kind, String livery)
	{
		var stack = spawner(kind).toStack();
		if (kind.liveries.contains(livery))
			stack.set(LIVERY.get(), livery);
		return stack;
	}

	public enum Kind
	{
		X_WING("xwing_t65b", 1, 0, true, 1, 1),
		LANDSPEEDER("landspeeder_x34", 2, 0.4, false, 1, 1),
		ZEPHYR("zephyr_j", 1, 0, false, 1, 1, "brown", "gray", "red", "white", "saddlebags"),
		A_WING("awing_rz1", 1, 0, true, 1, 4, "phoenix_one", "phoenix_two", "phoenix_leader", "trainer"),
		BIKE_74Z("speederbike_74z", 1, 0.25, false, 0.85F, 1.4F,
				"brown", "white", "navy", "olive", "gray", "black", "light_gray", "urban"),
		AVA_616("speederbike_ava_616", 1, 0.25, false, 0.95F, 1.3F),
		AVA_620("speederbike_ava_620", 1, 0.25, false, 1.1F, 1.3F),
		AVA_626("speederbike_ava_626", 1, 0.25, false, 0.95F, 1.3F, "outer_rim_garrison", "flaps"),
		TIE_LN("tie_ln", 1, 0, true, 4.5F, 5.3F);

		public final String id;
		public final int seats;
		public final double hover;
		public final List<String> liveries;
		private final boolean flying;
		private final float width;
		private final float height;

		Kind(String id, int seats, double hover, boolean flying, float width, float height, String... liveries)
		{
			this.id = id;
			this.seats = seats;
			this.hover = hover;
			this.flying = flying;
			this.width = width;
			this.height = height;
			this.liveries = List.of(liveries);
		}

		public boolean flying() { return flying; }
		public boolean armed() { return this == X_WING || this == A_WING; }

		Vec3 seat(int index)
		{
			return switch (this)
			{
				case X_WING -> new Vec3(0, 0, 3);
				case A_WING -> new Vec3(0, -1, 0);
				case LANDSPEEDER -> new Vec3(index == 0 ? -0.5 : 0.5, 0.1, 1.25);
				case ZEPHYR -> new Vec3(0, 0.13, 0.45);
				case BIKE_74Z -> new Vec3(0, 0.77, 0.60);
				case AVA_616, AVA_620, AVA_626 -> new Vec3(0, 0.42, 0.34);
				case TIE_LN -> new Vec3(0, 1.60, -0.13);
			};
		}
	}

	private static final class Spawner extends Item
	{
		private final Kind kind;

		private Spawner(Kind kind)
		{
			super(new Properties());
			this.kind = kind;
		}

		@Override
		public Component getName(ItemStack stack)
		{
			var livery = stack.getOrDefault(LIVERY.get(), "");
			if (kind.liveries.contains(livery))
				return Component.translatable("item.pswg.vehicle_livery", super.getName(stack),
						Component.translatable("livery.pswg." + livery));
			return super.getName(stack);
		}

		@Override
		public InteractionResult useOn(UseOnContext context)
		{
			if (context.getPlayer() == null)
				return InteractionResult.PASS;
			var level = context.getLevel();
			if (!level.isClientSide)
			{
				var ship = type(kind).create(level);
				if (ship == null)
					return InteractionResult.FAIL;
				var point = Vec3.atBottomCenterOf(context.getClickedPos().relative(context.getClickedFace())).add(0, kind == Kind.X_WING ? 3 : 0, 0);
				ship.setPos(point);
				ship.setHeading(context.getRotation());
				ship.setLivery(context.getItemInHand().getOrDefault(LIVERY.get(), ""));
				if (!ship.canSpawn() || !level.addFreshEntity(ship))
					return InteractionResult.FAIL;
				context.getItemInHand().consume(1, context.getPlayer());
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
	}
}
