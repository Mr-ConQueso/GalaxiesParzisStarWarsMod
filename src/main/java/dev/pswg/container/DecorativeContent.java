package dev.pswg.container;

import dev.pswg.Galaxies;
import dev.pswg.block.MultipartBlock;
import dev.pswg.block.WideBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

public final class DecorativeContent
{
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Galaxies.MODID);
	private static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Galaxies.MODID);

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
		block("cantina_stool", SoundType.WOOD, 0, Block.box(0, 0, 0, 16, 16, 16));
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
		column("gx1_moisture_condenser", SoundType.METAL, Block.box(3.2, 0, 3.2, 12.8, 16, 12.8), Block.box(3.2, 0, 3.2, 12.8, 8, 12.8));
		column("gx7_moisture_vaporator", SoundType.METAL, Block.box(5.24, 0, 5.24, 10.76, 16, 10.76), Block.box(5.24, 0, 5.24, 10.76, 8, 10.76));
		block("hoth_ceiling_light", SoundType.METAL, 13, Block.box(0, 7.46, 4.26, 16, 16, 11.74));
		block("mos_eisley_barrel", SoundType.METAL, 0, Block.box(3.24, 0, 3.24, 12.76, 16, 12.76));
		block("imperial_crate", SoundType.METAL, 0, Block.box(0, 0, 0.2, 16, 15.6, 15.8));
		block("octagonal_crate", SoundType.METAL, 0, Block.box(5.33, 0, 0, 10.67, 5.34, 16));
		block("waffle_crate", SoundType.METAL, 0, Block.box(1.99, 0, 0, 14, 4.45, 16));
		block("large_square_pipe", SoundType.METAL, 0, Block.box(0, 0, 0, 16, 16, 16));
		block("tube_machine", SoundType.METAL, 0, Shapes.block());
		column("tatooine_home_door", SoundType.METAL, Block.box(3.99, 0, 0, 12, 16, 16), Block.box(3.99, 0, 0, 12, 8, 16));
		block("scrap_heap", SoundType.METAL, 0, Block.box(0.5, 0, 1.03, 15.5, 4.04, 14.97));
		block("floor_cluster_light", SoundType.METAL, 13, Block.box(0, 0, 2.58, 16, 6.76, 13.42));

		for (String id : List.of(
				"bacta_bomb", "c1_personal_commlink", "commtech_reader", "electrobinoculars", "sonic_imploder", "tracking_fob",
				"paint_gun", "black_paint_gun", "blue_paint_gun", "brown_paint_gun", "cyan_paint_gun", "dark_gray_paint_gun",
				"green_paint_gun", "light_blue_paint_gun", "light_gray_paint_gun", "lime_paint_gun", "magenta_paint_gun",
				"orange_paint_gun", "pink_paint_gun", "purple_paint_gun", "red_paint_gun", "white_paint_gun", "yellow_paint_gun",
				"dc17m_replica", "e11d_replica", "e22_replica", "galaar_15_replica", "westar_35_replica", "westar_carbine_replica",
				"barm_st12_replica", "cr_2_replica", "ll_30_replica", "sx_21_replica", "cx_55_replica", "relby_k_23_replica",
				"relby_v_10_replica", "tl_50_replica", "z_6_replica", "a280c_replica", "padawan_kenobi_hilt", "malachor_hilt",
				"old_republic_hilt", "stellan_gios_hilt", "senate_hilt", "saber_emitter_1", "saber_emitter_2", "saber_emitter_3",
				"saber_emitter_4", "saber_grip_1", "saber_grip_2", "saber_grip_3", "mm9_rocket", "z6_av_rocket"))
			ITEMS.registerSimpleItem(id);
	}

	private DecorativeContent() {}

	public static void register(IEventBus bus)
	{
		BLOCKS.register(bus);
		BLOCK_ITEMS.register(bus);
		ITEMS.register(bus);
		bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
			if (event.getTabKey().equals(GalaxiesBlocks.CONSTRUCTION_TAB))
				BLOCK_ITEMS.getEntries().forEach(item -> event.accept(item.get()));
			if (event.getTabKey().equals(GalaxiesItems.ITEMS_TAB))
				ITEMS.getEntries().forEach(item -> event.accept(item.get()));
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
