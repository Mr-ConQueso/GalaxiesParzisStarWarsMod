package dev.pswg.plate;

import dev.pswg.Galaxies;
import dev.pswg.container.GalaxiesBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class Plates
{
	private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Galaxies.MODID);
	private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Galaxies.MODID);
	private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Galaxies.MODID);

	public static final TagKey<Item> PLATE_ITEMS = TagKey.create(Registries.ITEM, Galaxies.id("plate_items"));
	public static final TagKey<Item> MAIN_COURSE = TagKey.create(Registries.ITEM, Galaxies.id("main_course"));
	public static final DeferredBlock<PlateBlock> PLATE = BLOCKS.register("plate",
			() -> new PlateBlock(BlockBehaviour.Properties.of().strength(1F).sound(SoundType.METAL).noOcclusion()));
	public static final DeferredItem<BlockItem> BLOCK_ITEM = ITEMS.registerSimpleBlockItem("plate", PLATE);
	public static final DeferredItem<BlockItem> ITEM = ITEMS.registerSimpleBlockItem("plate_item", PLATE, new Item.Properties().stacksTo(1));
	public static final Supplier<BlockEntityType<PlateBlockEntity>> ENTITY = ENTITIES.register("plate",
			() -> BlockEntityType.Builder.of(PlateBlockEntity::new, PLATE.get()).build(null));

	public static void register(IEventBus bus)
	{
		BLOCKS.register(bus);
		ITEMS.register(bus);
		ENTITIES.register(bus);
		bus.addListener(Plates::populateTab);
		NeoForge.EVENT_BUS.addListener(Plates::allowSneakUse);
	}

	public static boolean isPlate(ItemStack stack)
	{
		return stack.is(ITEM.get()) || stack.is(BLOCK_ITEM.get());
	}

	private static void populateTab(BuildCreativeModeTabContentsEvent event)
	{
		if (event.getTabKey().equals(GalaxiesBlocks.CONSTRUCTION_TAB))
			event.accept(BLOCK_ITEM.get());
	}

	private static void allowSneakUse(PlayerInteractEvent.RightClickBlock event)
	{
		if (event.getUseBlock() == TriState.DEFAULT && event.getEntity().isShiftKeyDown()
				&& event.getLevel().getBlockEntity(event.getPos()) instanceof PlateBlockEntity plate && !plate.servings().isEmpty())
			event.setUseBlock(TriState.TRUE);
	}

	private Plates()
	{
	}
}
