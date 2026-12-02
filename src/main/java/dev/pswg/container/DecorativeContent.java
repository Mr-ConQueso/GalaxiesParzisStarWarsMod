package dev.pswg.container;

import dev.pswg.Galaxies;
import dev.pswg.block.MultipartBlock;
import dev.pswg.block.WideBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

public final class DecorativeContent
{
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Galaxies.MODID);
	private static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister.DataComponents COMPONENTS =
			DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Galaxies.MODID);

	public static final Supplier<DataComponentType<DyeColor>> PAINT_COLOR = COMPONENTS.registerComponentType("paint_color",
			builder -> builder.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));
	public static final DeferredItem<Item> PAINT_GUN = ITEMS.register("paint_gun", () -> new Item(new Item.Properties())
	{
		@Override
		public Component getName(ItemStack stack)
		{
			var color = stack.get(PAINT_COLOR.get());
			return color == null ? super.getName(stack) : Component.translatable("item.pswg.paint_gun.colored",
					Component.translatable("color.minecraft." + color.getName()));
		}
	});

	static
	{
		column("gray_antenna", SoundType.METAL, Block.box(4.01, 0, 3.81, 11.99, 16, 12.19), Block.box(4.01, 0, 3.81, 11.99, 16, 12.19));
		column("brown_antenna", SoundType.METAL, Block.box(4.01, 0, 3.81, 11.99, 16, 12.19), Block.box(4.01, 0, 3.81, 11.99, 16, 12.19));
		wide("bunk", SoundType.METAL, 0, Block.box(0, 0, 0, 16, 6, 16), Block.box(0, 0, 0, 16, 6, 16));
		wide("ceiling_panel_light", SoundType.METAL, 14, Block.box(4.21, 0, 0, 11.79, 16, 14.26), Block.box(4.21, 0, 1.74, 11.79, 16, 16));
		block("clothing_rack", SoundType.WOOD, 0, Block.box(0.93, 0, 0, 15.07, 13.82, 16));
		block("companion_crate", SoundType.METAL, 0, Block.box(0.49, 0, 0.49, 15.5, 15, 15.5));
		wide("double_companion_crate", SoundType.METAL, 0, Block.box(0.49, 0, 0, 15.5, 15, 15.5), Block.box(0.49, 0, 0.5, 15.5, 15, 16));
		column("satellite_dish", SoundType.METAL, Block.box(1.23, 0, 0, 14.77, 16, 16), Block.box(1.23, 0, 0, 14.77, 5.65, 16));
		column("imperial_console", SoundType.METAL, Block.box(0, 0, 0.99, 16, 16, 15), Block.box(0, 0, 0.99, 16, 8, 15));
		column("imperial_console_2", SoundType.METAL, Block.box(0, 0, 0.99, 16, 16, 15), Block.box(0, 0, 0.99, 16, 8, 15));
		column("imperial_console_3", SoundType.METAL, Block.box(0, 0, 0.99, 16, 16, 15), Block.box(0, 0, 0.99, 16, 8, 15));
		column("padded_crate", SoundType.METAL, Block.box(1.59, 0, 0, 14.4, 16, 16), Block.box(1.59, 0, 0, 14.4, 4.09, 16));
		block("cantina_chair", SoundType.WOOD, 0, Block.box(1.81, 0, 2.67, 14.19, 16, 13.33));
		block("cantina_table", SoundType.WOOD, 0, Block.box(0.04, 0, 0.04, 15.96, 16, 15.96));
		wide("cantina_table_set", SoundType.WOOD, 0, Block.box(1.3, 0, 0, 14.7, 16, 12.5), Block.box(1.3, 0, 3.5, 14.7, 16, 16));
		block("table_centerpiece", SoundType.GLASS, 0, Block.box(4.11, 0, 2.07, 11.89, 4.86, 13.93));
		column("tall_console", SoundType.METAL, Block.box(0.84, 0, 0, 15.16, 16, 16), Block.box(0.84, 0, 0, 15.16, 16, 16));
		column("white_tall_console", SoundType.METAL, Block.box(0.84, 0, 0, 15.16, 16, 16), Block.box(0.84, 0, 0, 15.16, 16, 16));
		column("imperial_door", SoundType.METAL, Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, 0, 16, 16, 16));
		wide("workshop_bench", SoundType.WOOD, 0, Block.box(0.88, 0, 0, 15.12, 16, 14.23), Block.box(0.88, 0, 1.77, 15.12, 16, 16));
		block("vase_1", SoundType.DECORATED_POT, 0, Block.box(5.63, 0, 4.02, 10.37, 12, 11.98));
		block("vase_2", SoundType.DECORATED_POT, 0, Block.box(3.01, 0, 3.68, 12.99, 16, 12.32));
		block("vase_3", SoundType.DECORATED_POT, 0, Block.box(1.37, 0, 2.12, 14.63, 16, 13.88));
		block("vase_4", SoundType.DECORATED_POT, 0, Block.box(4.5, 0, 4.5, 11.5, 15, 11.5));
		block("vase_5", SoundType.DECORATED_POT, 0, Block.box(4, 0, 6, 12, 15, 10));
		block("vase_6", SoundType.DECORATED_POT, 0, Block.box(3.42, 0, 5.33, 12.58, 16, 10.67));
		block("vase_7", SoundType.DECORATED_POT, 0, Block.box(0, 0, 0, 16, 14.5, 16));
		block("vase_3_small", SoundType.DECORATED_POT, 0, Block.box(5.5, 0, 5.5, 10.5, 6, 10.5));
		block("vase_3_miniature", SoundType.DECORATED_POT, 0, Block.box(6, 0, 6, 10, 5, 10));
		block("wall_console_1", SoundType.METAL, 0, Block.box(0, 4.5, 5, 2.71, 11.5, 11));
		block("wall_console_2", SoundType.METAL, 0, Block.box(0, 4.5, 4.61, 3, 11.5, 11.39));
		block("wall_console_3", SoundType.METAL, 0, Block.box(0, 3.5, 4.75, 3.25, 12.5, 11.25));
		block("wall_console_4", SoundType.METAL, 0, Block.box(0, 3.5, 4.5, 2, 12.5, 11.5));
		column("seismic_sensor", SoundType.METAL, Block.box(2.33, 0, 2.33, 13.67, 16, 13.67), Block.box(2.33, 0, 2.33, 13.67, 1, 13.67));
		block("hoth_ceiling_light", SoundType.METAL, 13, Block.box(0, 7.46, 4.26, 16, 16, 11.74));
		block("mos_eisley_barrel", SoundType.METAL, 0, Block.box(3.24, 0, 3.24, 12.76, 16, 12.76));

		for (String id : List.of(
				"bacta_bomb", "c1_personal_commlink", "commtech_reader", "electrobinoculars", "sonic_imploder", "tracking_fob",
				"mm9_rocket", "z6_av_rocket"))
			ITEMS.registerSimpleItem(id);
	}

	private DecorativeContent() {}

	public static void register(IEventBus bus)
	{
		BLOCKS.register(bus);
		BLOCK_ITEMS.register(bus);
		ITEMS.register(bus);
		COMPONENTS.register(bus);
		bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if (event.getTabKey().equals(GalaxiesBlocks.CONSTRUCTION_TAB))
				BLOCK_ITEMS.getEntries().forEach(item -> event.accept(item.get()));
			if (event.getTabKey().equals(GalaxiesItems.ITEMS_TAB))
			{
				ITEMS.getEntries().forEach(item -> event.accept(item.get()));
				for (DyeColor color : DyeColor.values())
				{
					var stack = PAINT_GUN.toStack();
					stack.set(PAINT_COLOR.get(), color);
					event.accept(stack);
				}
			}
		});
	}

	private static BlockBehaviour.Properties properties(SoundType sound, int light)
	{
		return BlockBehaviour.Properties.of().sound(sound).strength(1.5F).noOcclusion().lightLevel(state -> light);
	}

	private static void block(String id, SoundType sound, int light, VoxelShape shape)
	{
		add(id, () -> new LegacyConstruction.Decoration(properties(sound, light), shape));
	}

	private static void wide(String id, SoundType sound, int light, VoxelShape first, VoxelShape second)
	{
		add(id, () -> new WideBlock<>(properties(sound, light), null, first, second));
	}

	private static void column(String id, SoundType sound, VoxelShape bottom, VoxelShape top)
	{
		add(id, () -> new Column(properties(sound, 0), bottom, top));
	}

	private static void add(String id, Supplier<? extends Block> factory)
	{
		var block = BLOCKS.register(id, factory);
		BLOCK_ITEMS.registerSimpleBlockItem(id, block);
	}

	private static final class Column extends MultipartBlock<BlockEntity>
	{
		private static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);

		private Column(Properties properties, VoxelShape bottom, VoxelShape top)
		{
			super(properties, List.of(new Part(BlockPos.ZERO, bottom), new Part(BlockPos.ZERO.above(), top)), null, null);
		}

		@Override
		protected IntegerProperty partProperty() { return PART; }
	}
}
