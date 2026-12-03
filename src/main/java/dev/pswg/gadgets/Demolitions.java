package dev.pswg.gadgets;

import dev.pswg.GalaxiesConfig;
import com.mojang.serialization.Codec;
import dev.pswg.Galaxies;
import dev.pswg.container.GalaxiesBlocks;
import dev.pswg.container.GalaxiesItems;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class Demolitions
{
	public static final String NAMESPACE = "pswg_gadgets";
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NAMESPACE);
	private static final DeferredRegister.Items CORE_ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NAMESPACE);
	private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, NAMESPACE);
	private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, NAMESPACE);
	private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, NAMESPACE);
	private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, NAMESPACE);
	private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, NAMESPACE);

	public static final Supplier<DataComponentType<Long>> PRIMING_TIME =
			COMPONENTS.registerComponentType("priming_time", builder -> builder.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

	public static final TagKey<Block> FRAGMENTATION_DESTROY = TagKey.create(Registries.BLOCK, id("fragmentation_destroy"));
	public static final TagKey<Block> DETONATES_GRENADE = TagKey.create(Registries.BLOCK, id("detonates_grenade"));
	public static final TagKey<Block> GAS_PASS_THROUGH = TagKey.create(Registries.BLOCK, id("gas_pass_through"));

	public static final Supplier<SimpleParticleType> SCORCH = PARTICLES.register("inferno_scorch", () -> new SimpleParticleType(false));
	public static final Supplier<SimpleParticleType> DENSE_SCORCH = PARTICLES.register("dense_inferno_scorch", () -> new SimpleParticleType(false));
	public static final Supplier<SimpleParticleType> WIRE_LASER = PARTICLES.register("tripwire_laser", () -> new SimpleParticleType(false));
	public static final Supplier<SimpleParticleType> EXPLOSION_SMOKE = PARTICLES.register("explosion_smoke", () -> new SimpleParticleType(false));
	public static final Supplier<SimpleParticleType> FRAGMENTATION_SPARK = PARTICLES.register("fragmentation_grenade_spark", () -> new SimpleParticleType(false));
	public static final Supplier<SimpleParticleType> FRAGMENTATION_WAVE = PARTICLES.register("fragmentation_grenade_wave", () -> new SimpleParticleType(true));
	public static final Supplier<ParticleType<GasParticleOptions>> SMOKE_PARTICLES = PARTICLES.register("smoke", GasParticleOptions::createType);
	public static final Supplier<ParticleType<GasParticleOptions>> NERVE_PARTICLES = PARTICLES.register("nerve_gas", GasParticleOptions::createType);

	public static final TagKey<Block> INFERNO_CHAR = TagKey.create(Registries.BLOCK, id("inferno_char"));
	public static final TagKey<Block> INFERNO_DESTROY = TagKey.create(Registries.BLOCK, id("inferno_destroy"));
	public static final net.neoforged.neoforge.registries.DeferredHolder<MobEffect, MobEffect> INTOXICATED =
			EFFECTS.register("intoxicated", Intoxicated::new);
	public static final DeferredBlock<Block> CHARRED = BLOCKS.registerSimpleBlock("charred_block", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));
	public static final DeferredBlock<Block> FERTILE = BLOCKS.register("fertile_dirt",
			() -> new FertileDirt(BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).randomTicks()));

	public static final DeferredItem<GrenadeItem> THERMAL = grenade("thermal_detonator", Variant.THERMAL);
	public static final DeferredItem<GrenadeItem> FRAGMENTATION = grenade("fragmentation_grenade", Variant.FRAGMENTATION);
	public static final DeferredItem<GrenadeItem> SMOKE = grenade("smoke_signal_grenade", Variant.SMOKE);
	public static final DeferredItem<GrenadeItem> IMPACT = grenade("impact_grenade", Variant.IMPACT);
	public static final DeferredItem<PressureMineItem> MINE = ITEMS.register("pressure_mine", () -> new PressureMineItem(Variant.PRESSURE, new Item.Properties()));

	public static final DeferredItem<GrenadeItem> NERVE = grenade("nerve_gas_grenade", Variant.NERVE);
	public static final DeferredItem<GrenadeItem> INFERNO = grenade("inferno_grenade", Variant.INFERNO);
	public static final DeferredItem<GrenadeItem> CRYOBAN = grenade("cryoban_grenade", Variant.CRYOBAN);
	public static final DeferredItem<GrenadeItem> SONIC = CORE_ITEMS.register("sonic_imploder",
			() -> new GrenadeItem(Variant.SONIC, new Item.Properties()));
	public static final DeferredItem<GrenadeItem> BACTA = CORE_ITEMS.register("bacta_bomb",
			() -> new GrenadeItem(Variant.BACTA, new Item.Properties()));
	public static final DeferredItem<PressureMineItem> TRIPWIRE = ITEMS.register("tripwire_mine",
			() -> new PressureMineItem(Variant.TRIPWIRE, new Item.Properties()));
	private static final DeferredItem<net.minecraft.world.item.BlockItem> CHARRED_ITEM = ITEMS.registerSimpleBlockItem("charred_block", CHARRED);

	public static final DeferredBlock<ChargeClusterBlock> THERMAL_CLUSTER = cluster("thermal_detonator_block", Variant.THERMAL, ChargeClusterShapes.THERMAL, 5);
	// Older worlds can still contain the four- and five-grenade states.
	public static final DeferredBlock<ChargeClusterBlock> FRAG_CLUSTER = cluster("fragmentation_grenade_block", Variant.FRAGMENTATION, ChargeClusterShapes.FRAGMENTATION, 3);
	public static final DeferredBlock<ChargeClusterBlock> SMOKE_CLUSTER = cluster("smoke_signal_grenade_block", Variant.SMOKE, ChargeClusterShapes.THERMAL, 5);
	public static final DeferredBlock<ChargeClusterBlock> IMPACT_CLUSTER = cluster("impact_grenade_block", Variant.IMPACT, ChargeClusterShapes.IMPACT, 4);
	public static final DeferredBlock<ChargeClusterBlock> NERVE_CLUSTER = cluster("nerve_gas_grenade_block", Variant.NERVE, ChargeClusterShapes.NERVE, 3);
	public static final DeferredBlock<ChargeClusterBlock> INFERNO_CLUSTER = cluster("inferno_grenade_block", Variant.INFERNO, ChargeClusterShapes.INFERNO, 3);
	public static final DeferredBlock<ChargeClusterBlock> CRYOBAN_CLUSTER = cluster("cryoban_grenade_block", Variant.CRYOBAN, ChargeClusterShapes.CRYOBAN, 5);

	public static final Supplier<EntityType<GadgetCharge>> THERMAL_ENTITY = entity("thermal_detonator", Variant.THERMAL, 0.2F, 0.2F);
	public static final Supplier<EntityType<GadgetCharge>> FRAGMENTATION_ENTITY = entity("fragmentation_grenade", Variant.FRAGMENTATION, 0.2F, 0.4F);
	public static final Supplier<EntityType<GadgetCharge>> SMOKE_ENTITY = entity("smoke_grenade", Variant.SMOKE, 0.2F, 0.2F);
	public static final Supplier<EntityType<GadgetCharge>> IMPACT_ENTITY = entity("impact_grenade", Variant.IMPACT, 0.3F, 0.3F);
	public static final Supplier<EntityType<GadgetCharge>> MINE_ENTITY = entity("pressure_mine", Variant.PRESSURE, 0.2F, 0.1F);
	public static final Supplier<EntityType<SmokeCloud>> SMOKE_CLOUD = ENTITIES.register("smoke",
			() -> EntityType.Builder.<SmokeCloud>of(SmokeCloud::new, MobCategory.MISC).sized(2F, 2F).clientTrackingRange(10).updateInterval(20)
					.build(id("smoke").toString()));
	public static final Supplier<EntityType<GadgetCharge>> NERVE_ENTITY = entity("nerve_gas_grenade", Variant.NERVE, 0.2F, 0.4F);
	public static final Supplier<EntityType<GadgetCharge>> INFERNO_ENTITY = entity("inferno_grenade", Variant.INFERNO, 0.15F, 0.3F);
	public static final Supplier<EntityType<GadgetCharge>> CRYOBAN_ENTITY = entity("cryoban_grenade", Variant.CRYOBAN, 0.2F, 0.4375F);
	public static final Supplier<EntityType<GadgetCharge>> SONIC_ENTITY = entity("sonic_imploder", Variant.SONIC, 0.25F, 0.25F);
	public static final Supplier<EntityType<GadgetCharge>> BACTA_ENTITY = entity("bacta_bomb", Variant.BACTA, 0.25F, 0.25F);
	public static final Supplier<EntityType<GadgetCharge>> TRIPWIRE_ENTITY = entity("tripwire_mine", Variant.TRIPWIRE, 0.2F, 0.1F);
	public static final Supplier<EntityType<SmokeCloud>> NERVE_CLOUD = ENTITIES.register("nerve_gas",
			() -> EntityType.Builder.<SmokeCloud>of((type, level) -> new SmokeCloud(type, level, SmokeCloud.Kind.NERVE), MobCategory.MISC)
					.sized(2F, 2F).clientTrackingRange(10).updateInterval(20).build(id("nerve_gas").toString()));
	public static final Supplier<EntityType<SmokeCloud>> BACTA_CLOUD = ENTITIES.register("bacta_cloud",
			() -> EntityType.Builder.<SmokeCloud>of((type, level) -> new SmokeCloud(type, level, SmokeCloud.Kind.BACTA), MobCategory.MISC)
					.sized(1F, 0.75F).clientTrackingRange(8).updateInterval(20).build(id("bacta_cloud").toString()));

	private static final Map<String, Supplier<SoundEvent>> REGISTERED_SOUNDS = new HashMap<>();
	public static final ResourceLocation SONIC_BLAST_ID = id("sonic_imploder.explode");
	public static final Supplier<SoundEvent> SONIC_BLAST = SOUNDS.register(SONIC_BLAST_ID.getPath(),
			() -> SoundEvent.createVariableRangeEvent(SONIC_BLAST_ID));

	static
	{
		ITEMS.registerSimpleBlockItem("fertile_dirt", FERTILE);
		for (String sound : List.of("shared.arm", "shared.disarm", "shared.throw", "thermaldetonator.beep",
				"thermaldetonator.explode", "fragmentationgrenade.beep", "fragmentationgrenade.explode1",
				"fragmentationgrenade.explode2", "fragmentationgrenade.explode3", "fragmentationgrenade.explode4"))
			REGISTERED_SOUNDS.put(sound, SOUNDS.register(sound, () -> SoundEvent.createVariableRangeEvent(id(sound))));
	}

	public static void register(IEventBus bus)
	{
		ITEMS.register(bus);
		CORE_ITEMS.register(bus);
		BLOCKS.register(bus);
		COMPONENTS.register(bus);
		ENTITIES.register(bus);
		EFFECTS.register(bus);
		PARTICLES.register(bus);
		SOUNDS.register(bus);
		bus.addListener(Demolitions::populateTabs);
		bus.addListener(Demolitions::registerDispenserBehaviors);
		bus.addListener(GadgetInput::register);
		bus.addListener(SonicBlast::register);
	}

	private static void populateTabs(BuildCreativeModeTabContentsEvent event)
	{
		if (event.getTabKey().equals(GalaxiesItems.GEAR_TAB))
		{
			for (var variant : Variant.values())
				event.accept(variant.item());
		}
		if (event.getTabKey().equals(GalaxiesBlocks.WORLDGEN_TAB))
			event.accept(CHARRED_ITEM.get());
	}

	private static void registerDispenserBehaviors(FMLCommonSetupEvent event)
	{
		event.enqueueWork(() -> {
			for (var variant : Variant.values())
				if (variant.item() instanceof GrenadeItem grenade)
					DispenserBlock.registerProjectileBehavior(grenade);
		});
	}

	private static DeferredItem<GrenadeItem> grenade(String name, Variant variant)
	{
		return ITEMS.register(name, () -> new GrenadeItem(variant, new Item.Properties()));
	}

	private static DeferredBlock<ChargeClusterBlock> cluster(String name, Variant variant, VoxelShape[] shapes, int capacity)
	{
		return BLOCKS.register(name, () -> ChargeClusterBlock.create(variant, shapes, capacity));
	}

	private static Supplier<EntityType<GadgetCharge>> entity(String name, Variant variant, float width, float height)
	{
		return ENTITIES.register(name, () -> EntityType.Builder.<GadgetCharge>of((type, level) -> new GadgetCharge(type, level, variant), MobCategory.MISC)
				.sized(width, height).clientTrackingRange(8).updateInterval(2).build(id(name).toString()));
	}

	public static ResourceLocation id(String path)
	{
		return ResourceLocation.fromNamespaceAndPath(NAMESPACE, path);
	}

	public static SoundEvent sound(String path)
	{
		return REGISTERED_SOUNDS.get(path).get();
	}

	public enum Variant
	{
		THERMAL(150, 5F), FRAGMENTATION(50, 4F), SMOKE(80, 0F), IMPACT(250, 1.5F), NERVE(60, 0F),
		INFERNO(80, 4F), CRYOBAN, PRESSURE(50, 2F), TRIPWIRE(60, 2.5F), SONIC, BACTA;

		private final int delay;
		private final float power;

		Variant()
		{
			this(0, 0F);
		}

		Variant(int delay, float power)
		{
			this.delay = delay;
			this.power = power;
		}

		int fuseTicks()
		{
			return switch (this)
			{
				case SONIC -> GalaxiesConfig.serverValue(GalaxiesConfig.SONIC_FUSE_TICKS);
				case BACTA -> GalaxiesConfig.serverValue(GalaxiesConfig.BACTA_FUSE_TICKS);
				case CRYOBAN -> GalaxiesConfig.serverValue(GalaxiesConfig.CRYOBAN_FUSE_TICKS);
				default -> delay;
			};
		}

		float basePower()
		{
			return switch (this)
			{
				case SONIC -> GalaxiesConfig.serverValue(GalaxiesConfig.SONIC_BLAST_POWER).floatValue();
				case CRYOBAN -> GalaxiesConfig.serverValue(GalaxiesConfig.CRYOBAN_RADIUS).floatValue();
				default -> power;
			};
		}

		public EntityType<GadgetCharge> entityType()
		{
			return switch (this)
			{
				case THERMAL -> THERMAL_ENTITY.get();
				case FRAGMENTATION -> FRAGMENTATION_ENTITY.get();
				case SMOKE -> SMOKE_ENTITY.get();
				case IMPACT -> IMPACT_ENTITY.get();
				case PRESSURE -> MINE_ENTITY.get();
				case TRIPWIRE -> TRIPWIRE_ENTITY.get();
				case NERVE -> NERVE_ENTITY.get();
				case INFERNO -> INFERNO_ENTITY.get();
				case CRYOBAN -> CRYOBAN_ENTITY.get();
				case SONIC -> SONIC_ENTITY.get();
				case BACTA -> BACTA_ENTITY.get();
			};
		}

		public Item item()
		{
			return switch (this)
			{
				case THERMAL -> Demolitions.THERMAL.get();
				case FRAGMENTATION -> Demolitions.FRAGMENTATION.get();
				case SMOKE -> Demolitions.SMOKE.get();
				case IMPACT -> Demolitions.IMPACT.get();
				case PRESSURE -> MINE.get();
				case TRIPWIRE -> Demolitions.TRIPWIRE.get();
				case NERVE -> Demolitions.NERVE.get();
				case INFERNO -> Demolitions.INFERNO.get();
				case CRYOBAN -> Demolitions.CRYOBAN.get();
				case SONIC -> Demolitions.SONIC.get();
				case BACTA -> Demolitions.BACTA.get();
			};
		}

		public ChargeClusterBlock cluster()
		{
			return switch (this)
			{
				case THERMAL -> THERMAL_CLUSTER.get();
				case FRAGMENTATION -> FRAG_CLUSTER.get();
				case SMOKE -> SMOKE_CLUSTER.get();
				case IMPACT -> IMPACT_CLUSTER.get();
				case NERVE -> NERVE_CLUSTER.get();
				case INFERNO -> INFERNO_CLUSTER.get();
				case CRYOBAN -> CRYOBAN_CLUSTER.get();
				case PRESSURE, TRIPWIRE, SONIC, BACTA -> throw new IllegalStateException("No cluster block for " + this);
			};
		}

		boolean isMine()
		{
			return this == PRESSURE || this == TRIPWIRE;
		}

		boolean armsOnThrow()
		{
			return this == SONIC || this == BACTA;
		}

	}

	private Demolitions()
	{
	}
}
