package dev.pswg.container;

import dev.pswg.Galaxies;
import dev.pswg.block.AntennaBlock;
import dev.pswg.block.BunkBlock;
import dev.pswg.block.MultipartBlock;
import dev.pswg.block.WideBlock;
import dev.pswg.blockEntity.CorrugatedCrateBlockEntity;
import dev.pswg.util.VoxelShapeUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.GameData;

import java.util.List;
import java.util.function.Supplier;

public final class DecorativeContent
{
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Galaxies.MODID);
	private static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Galaxies.MODID);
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
	public static final DeferredItem<SpyglassItem> ELECTROBINOCULARS = ITEMS.register("electrobinoculars",
			() -> new SpyglassItem(new Item.Properties().stacksTo(1)));

	public static final Supplier<EntityType<CantinaSeat>> SEAT = ENTITIES.register("cantina_seat",
			() -> EntityType.Builder.<CantinaSeat>of(CantinaSeat::new, MobCategory.MISC).sized(0.1F, 0.1F)
					.noSave().noSummon().clientTrackingRange(5).build("pswg:cantina_seat"));
	public static final DeferredBlock<BunkBlock> BUNK = add("bunk",
			() -> new BunkBlock(properties(SoundType.METAL, 0).pushReaction(PushReaction.DESTROY)));

	private static final VoxelShape CHAIR = Shapes.or(Block.box(1.81, 0, 2.67, 14.19, 7.1, 13.33),
			Block.box(10.4, 7.1, 2.67, 14.19, 16, 13.33));
	static final DeferredBlock<Storage> COMPANION_CRATE;
	static final DeferredBlock<WideBlock<CorrugatedCrateBlockEntity>> DOUBLE_COMPANION_CRATE;
	static final DeferredBlock<Storage> MOS_EISLEY_BARREL;

	static
	{
		add("gray_antenna", () -> new AntennaBlock(properties(SoundType.METAL, 0)));
		add("brown_antenna", () -> new AntennaBlock(properties(SoundType.METAL, 0)));
		wide("ceiling_panel_light", SoundType.METAL, 14, Block.box(4.21, 0, 0, 11.79, 16, 14.26), Block.box(4.21, 0, 1.74, 11.79, 16, 16));
		block("clothing_rack", SoundType.WOOD, 0, Block.box(0.93, 0, 0, 15.07, 13.82, 16));
		COMPANION_CRATE = add("companion_crate", () -> new Storage(Block.box(0.49, 0, 0.49, 15.5, 15, 15.5)));
		DOUBLE_COMPANION_CRATE = add("double_companion_crate",
				() -> new WideBlock<>(properties(SoundType.METAL, 0), Crates.COMPANION_STORAGE,
						Block.box(0.49, 0, 0, 15.5, 15, 15.5), Block.box(0.49, 0, 0.5, 15.5, 15, 16)));
		column("satellite_dish", SoundType.METAL, Block.box(1.23, 0, 0, 14.77, 16, 16), Block.box(1.23, 0, 0, 14.77, 5.65, 16), true);
		column("imperial_console", SoundType.METAL, Block.box(0, 0, 0.99, 16, 16, 15), Block.box(0, 0, 0.99, 16, 8, 15), true);
		column("imperial_console_2", SoundType.METAL, Block.box(0, 0, 0.99, 16, 16, 15), Block.box(0, 0, 0.99, 16, 8, 15), true);
		column("imperial_console_3", SoundType.METAL, Block.box(0, 0, 0.99, 16, 16, 15), Block.box(0, 0, 0.99, 16, 8, 15), true);
		column("padded_crate", SoundType.METAL, Block.box(1.59, 0, 0, 14.4, 16, 16), Block.box(1.59, 0, 0, 14.4, 4.09, 16));
		add("cantina_chair", () -> new PlayerFacingDecoration(properties(SoundType.WOOD, 0), CHAIR)
		{
			@Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
			{
				return CantinaSeat.sit(level, pos, state, player, state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite());
			}
		});
		add("cantina_table", () -> new PlayerFacingDecoration(properties(SoundType.WOOD, 0), Block.box(0.04, 0, 0.04, 15.96, 16, 15.96)));
		add("cantina_table_set", () -> new TableSet(properties(SoundType.WOOD, 0)));
		block("table_centerpiece", SoundType.GLASS, 0, Block.box(4.11, 0, 2.07, 11.89, 4.86, 13.93));
		column("tall_console", SoundType.METAL, Block.box(0.84, 0, 0, 15.16, 16, 16), Block.box(0.84, 0, 0, 15.16, 16, 16), true);
		column("white_tall_console", SoundType.METAL, Block.box(0.84, 0, 0, 15.16, 16, 16), Block.box(0.84, 0, 0, 15.16, 16, 16), true);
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
		wallConsole("wall_console_1", Block.box(0, 4.5, 5, 2.71, 11.5, 11));
		wallConsole("wall_console_2", Block.box(0, 4.5, 4.61, 3, 11.5, 11.39));
		wallConsole("wall_console_3", Block.box(0, 3.5, 4.75, 3.25, 12.5, 11.25));
		wallConsole("wall_console_4", Block.box(0, 3.5, 4.5, 2, 12.5, 11.5));
		MOS_EISLEY_BARREL = add("mos_eisley_barrel", () -> new Storage(Block.box(3.24, 0, 3.24, 12.76, 16, 12.76)));

		for (String id : List.of(
				"c1_personal_commlink", "commtech_reader", "tracking_fob",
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
		ENTITIES.register(bus);
		bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			var home = BuiltInRegistries.POINT_OF_INTEREST_TYPE.getHolderOrThrow(PoiTypes.HOME);
			for (var state : BUNK.get().getStateDefinition().getPossibleStates())
				if (state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD)
					GameData.getBlockStatePointOfInterestTypeMap().put(state, home);
		}));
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
		column(id, sound, bottom, top, false);
	}

	private static void column(String id, SoundType sound, VoxelShape bottom, VoxelShape top, boolean reversePlacement)
	{
		add(id, () -> new Column(properties(sound, 0), bottom, top, reversePlacement));
	}

	private static void wallConsole(String id, VoxelShape shape)
	{
		add(id, () -> new LegacyConstruction.Decoration(properties(SoundType.METAL, 0), shape)
		{
			@Override protected Direction placementFacing(BlockPlaceContext context)
			{
				return context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : super.placementFacing(context);
			}
		});
	}

	private static <T extends Block> DeferredBlock<T> add(String id, Supplier<T> factory)
	{
		var block = BLOCKS.register(id, factory);
		BLOCK_ITEMS.registerSimpleBlockItem(id, block);
		return block;
	}

	private static class PlayerFacingDecoration extends LegacyConstruction.Decoration
	{
		PlayerFacingDecoration(Properties properties, VoxelShape shape) { super(properties, shape); }
		@Override protected Direction placementFacing(BlockPlaceContext context) { return context.getHorizontalDirection(); }
	}

	static final class Storage extends LegacyConstruction.Decoration implements EntityBlock
	{
		Storage(VoxelShape shape) { super(DecorativeContent.properties(SoundType.METAL, 0).pushReaction(PushReaction.BLOCK), shape); }

		@Override
		public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
		{
			return Crates.COMPANION_STORAGE.get().create(pos, state);
		}

		@Override
		protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos)
		{
			return level.getBlockEntity(pos) instanceof CorrugatedCrateBlockEntity crate ? crate : null;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
		{
			var menu = getMenuProvider(state, level, pos);
			if (menu == null)
				return InteractionResult.PASS;
			if (!level.isClientSide)
				player.openMenu(menu);
			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		@Override
		protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving)
		{
			if (!level.isClientSide && !level.restoringBlockSnapshots)
				Containers.dropContentsOnDestroy(state, replacement, level, pos);
			super.onRemove(state, level, pos, replacement, moving);
		}
	}

	private static final class TableSet extends WideBlock<BlockEntity>
	{
		TableSet(Properties properties)
		{
			super(properties, null, VoxelShapeUtil.rotate(CHAIR, 1), Block.box(1.3, 0, 3.5, 14.7, 16, 16));
		}

		@Override protected Direction placementFacing(BlockPlaceContext context) { return context.getHorizontalDirection(); }

		@Override
		protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
		{
			var anchor = pos.subtract(offset(state, partIndex(state)));
			var chair = level.getBlockState(anchor);
			var facing = state.getValue(FACING);
			if (!chair.is(this) || partIndex(chair) != 0 || chair.getValue(FACING) != facing)
				return InteractionResult.PASS;
			return CantinaSeat.sit(level, anchor, chair, player, facing.getCounterClockWise());
		}
	}

	private static final class Column extends MultipartBlock<BlockEntity>
	{
		private static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);

		private final boolean reversePlacement;

		private Column(Properties properties, VoxelShape bottom, VoxelShape top, boolean reversePlacement)
		{
			super(properties, List.of(new Part(BlockPos.ZERO, bottom), new Part(BlockPos.ZERO.above(), top)), null, null);
			this.reversePlacement = reversePlacement;
		}

		@Override protected Direction placementFacing(BlockPlaceContext context)
		{
			return reversePlacement ? context.getHorizontalDirection() : super.placementFacing(context);
		}

		@Override
		protected IntegerProperty partProperty() { return PART; }
	}
}
