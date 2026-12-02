package dev.pswg.gametest;

import com.mojang.authlib.GameProfile;
import dev.pswg.Galaxies;
import dev.pswg.block.AntennaBlock;
import dev.pswg.block.ImperialLighting;
import dev.pswg.block.MultipartBlock;
import dev.pswg.blockEntity.CorrugatedCrateBlockEntity;
import dev.pswg.blasters.BlasterWorkbench;
import dev.pswg.container.Crates;
import dev.pswg.container.DecorativeContent;
import dev.pswg.container.GalaxiesItems;
import dev.pswg.container.LegacyConstruction;
import dev.pswg.rendering.p3d.P3dModel;
import dev.pswg.sabers.Sabers;
import dev.pswg.screen.CorrugatedCrateMenu;
import dev.pswg.utilities.LegacyUtilities;
import dev.pswg.utilities.MoistureVaporator;
import dev.pswg.utilities.SlidingDoor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@GameTestHolder(Galaxies.MODID)
@PrefixGameTestTemplate(false)
public final class ConstructionGameTests
{
	private static InteractionResult place(GameTestHelper test, Block block, BlockPos pos, Player player, Direction look)
	{
		return place(test, new ItemStack(block), pos, player, look);
	}

	private static InteractionResult place(GameTestHelper test, ItemStack stack, BlockPos pos, Player player, Direction look)
	{
		var support = test.absolutePos(pos.below());
		player.setYRot(look.toYRot());
		player.setPos(Vec3.atBottomCenterOf(test.absolutePos(pos.relative(look.getOpposite(), 3))));
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		var hit = new BlockHitResult(Vec3.atCenterOf(support).add(0, 0.5, 0), Direction.UP, support, false);
		return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}

	@GameTest(template = "port_test_empty")
	public static void decorativeAssembliesPlaceAndDropFromEitherPart(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var anchor = new BlockPos(2, 1, 2);
		test.setBlock(anchor.below(), Blocks.STONE);
		for (String id : List.of("cantina_table_set", "tall_console"))
		{
			var block = (MultipartBlock<?>) BuiltInRegistries.BLOCK.get(Galaxies.id(id));
			var extension = anchor.offset(block.eastFacingOffset(1).rotate(Rotation.CLOCKWISE_180));
			test.setBlock(extension, Blocks.STONE);
			test.assertTrue(!place(test, block, anchor, player, Direction.WEST).consumesAction(), "Obstruction refuses " + id);
			test.assertBlockPresent(Blocks.AIR, anchor);
			test.setBlock(extension, Blocks.AIR);
			test.assertTrue(place(test, block, anchor, player, Direction.WEST).consumesAction(), "The item places " + id);
			test.assertBlockPresent(block, extension);
			level.destroyBlock(test.absolutePos(extension), true);
			test.assertBlockPresent(Blocks.AIR, anchor);
			test.assertBlockPresent(Blocks.AIR, extension);
			test.assertItemEntityCountIs(block.asItem(), anchor, 3, 1);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void antennasUseAFullPixelGridAndFourCells(GameTestHelper test) throws IOException
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var base = new BlockPos(2, 1, 2);
		var tip = base.above(3);
		test.setBlock(base.below(), Blocks.STONE);
		for (int height = 0; height < 4; height++)
			test.setBlock(base.above(height), Blocks.AIR);
		for (var id : List.of("gray_antenna", "brown_antenna"))
		{
			var antenna = (AntennaBlock) BuiltInRegistries.BLOCK.get(Galaxies.id(id));
			try (var stream = ConstructionGameTests.class.getResourceAsStream("/assets/pswg/models/block/collection/" + id + ".p3d"))
			{
				var mesh = P3dModel.read(stream, true);
				test.assertValueEqual(mesh.modelBounds(), new AABB(-0.5, 0, -0.5, 0.5, 4, 0.5), "The mesh fits exactly in the four-cell column");
				for (var part : mesh.roots())
					for (var face : part.faces())
						for (var vertex : face.vertices())
							test.assertTrue(vertex.x() * 16 == Math.rint(vertex.x() * 16)
									&& vertex.y() * 16 == Math.rint(vertex.y() * 16)
									&& vertex.z() * 16 == Math.rint(vertex.z() * 16), "Antenna vertices are on the block pixel grid");
			}
			test.setBlock(tip, Blocks.STONE);
			test.assertTrue(!place(test, antenna, base, player, Direction.WEST).consumesAction(), "The uppermost cell must be clear");
			test.assertBlockPresent(Blocks.AIR, base);
			test.setBlock(tip, Blocks.AIR);
			test.assertTrue(place(test, antenna, base, player, Direction.WEST).consumesAction(), "The full antenna places");
			for (int height = 0; height < 4; height++)
				test.assertValueEqual(antenna.partIndex(test.getBlockState(base.above(height))), height, "Each block selects the matching mesh slice");
			level.destroyBlock(test.absolutePos(tip), true);
			for (int height = 0; height < 4; height++)
				test.assertBlockPresent(Blocks.AIR, base.above(height));
			test.assertItemEntityCountIs(antenna.asItem(), base, 5, 1);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void bunkPlacesAndSetsSpawnLikeAVanillaBed(GameTestHelper test)
	{
		var level = test.getLevel();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bunk-test"), false);
		var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), ClientInformation.createDefault());
		new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player, cookie);
		var bunk = DecorativeContent.BUNK.get();
		var foot = new BlockPos(2, 1, 2);
		var head = foot.east();
		test.setBlock(foot.below(), Blocks.STONE);
		test.setBlock(head.below(), Blocks.STONE);
		test.setBlock(head, Blocks.STONE);
		test.assertTrue(!place(test, bunk, foot, player, Direction.EAST).consumesAction(), "The bed rejects an obstructed head");
		test.setBlock(head, Blocks.AIR);
		test.assertTrue(place(test, bunk, foot, player, Direction.EAST).consumesAction(), "The bunk places along the player's view");
		test.assertValueEqual(test.getBlockState(foot).getValue(BedBlock.PART), BedPart.FOOT, "The clicked base is the foot");
		test.assertValueEqual(test.getBlockState(head).getValue(BedBlock.PART), BedPart.HEAD, "The head occupies the next cell");
		test.assertTrue(test.getBlockState(head).is(net.minecraft.tags.BlockTags.BEDS)
				&& PoiTypes.forState(test.getBlockState(head)).orElseThrow().is(PoiTypes.HOME), "Villagers can find the bunk");
		var pos = test.absolutePos(foot);
		player.setPos(Vec3.atBottomCenterOf(pos.west()));
		var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		test.getBlockState(foot).useWithoutItem(level, player, hit);
		test.assertValueEqual(player.getRespawnPosition(), test.absolutePos(head), "Interacting with the foot sets the vanilla respawn point");
		if (player.isSleeping())
			player.stopSleepInBed(true, false);
		level.destroyBlock(pos, true);
		test.assertBlockPresent(Blocks.AIR, head);
		test.assertItemEntityCountIs(bunk.asItem(), foot, 3, 1);
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void catalogFurnitureUsesPlayerAndWallFacing(GameTestHelper test)
	{
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var support = new BlockPos(3, 0, 3);
		test.setBlock(support, Blocks.STONE);
		var floor = test.absolutePos(support);
		player.setYRot(Direction.SOUTH.toYRot());
		player.setPos(Vec3.atBottomCenterOf(floor.north(3).above()));
		for (String id : List.of("imperial_console", "imperial_console_2", "imperial_console_3", "satellite_dish",
				"cantina_chair", "cantina_table", "cantina_table_set", "tall_console", "white_tall_console"))
		{
			var block = BuiltInRegistries.BLOCK.get(Galaxies.id(id));
			var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
			var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
			var state = block.getStateForPlacement(context);
			test.assertValueEqual(state.getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.SOUTH, id + " reverses its prior placement");
		}

		for (int index = 1; index <= 4; index++)
		{
			var block = BuiltInRegistries.BLOCK.get(Galaxies.id("wall_console_" + index));
			var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0.5, 0, 0), Direction.EAST, floor, false);
			var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
			var state = block.getStateForPlacement(context);
			test.assertValueEqual(state.getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.EAST, "The console follows the wall face");
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void cantinaSeatsAreExclusiveAndFaceTheTable(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var other = test.makeMockPlayer(GameType.SURVIVAL);
		var chair = BuiltInRegistries.BLOCK.get(Galaxies.id("cantina_chair"));
		var set = BuiltInRegistries.BLOCK.get(Galaxies.id("cantina_table_set"));
		var anchor = new BlockPos(3, 1, 3);
		var table = anchor.north();
		test.setBlock(anchor.below(), Blocks.STONE);
		test.setBlock(table.below(), Blocks.STONE);
		test.assertTrue(place(test, chair, anchor, player, Direction.EAST).consumesAction(), "The chair places");
		var state = test.getBlockState(anchor);
		test.assertValueEqual(state.getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.EAST, "The chair front faces the player");
		var pos = test.absolutePos(anchor);
		var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		test.assertTrue(state.useWithoutItem(level, player, hit).consumesAction() && player.isPassenger(), "The player can sit");
		state.useWithoutItem(level, other, hit);
		test.assertTrue(!other.isPassenger(), "The occupied chair has no second seat");
		var chairSeat = player.getVehicle();
		test.setBlock(anchor, Blocks.AIR);
		test.runAfterDelay(3, () -> {
			test.assertTrue(!player.isPassenger() && !chairSeat.isAlive(), "Breaking a chair releases its rider and removes the seat");
			test.assertTrue(place(test, set, anchor, player, Direction.EAST).consumesAction(), "The table set places");
			test.assertBlockPresent(set, table);
			var tablePos = test.absolutePos(table);
			var tableHit = new BlockHitResult(Vec3.atCenterOf(tablePos), Direction.UP, tablePos, false);
			test.getBlockState(table).useWithoutItem(level, player, tableHit);
			test.assertTrue(player.isPassenger() && player.getVehicle().blockPosition().equals(pos)
					&& Direction.fromYRot(player.getVehicle().getYRot()) == Direction.NORTH, "Either half seats the rider facing the table");
			test.setBlock(table, Blocks.AIR);
			test.runAfterDelay(3, () -> {
				test.assertTrue(!player.isPassenger(), "Breaking the tabletop also clears its seat");
				test.succeed();
			});
		});
	}

	@GameTest(template = "port_test_empty")
	public static void imperialDoorUsesFixedAnimatedPanel(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var block = LegacyUtilities.IMPERIAL_DOOR.get();
		var lower = new BlockPos(2, 1, 2);
		var top = lower.above();
		test.setBlock(lower.below(), Blocks.STONE);
		test.setBlock(top, Blocks.STONE);
		test.assertTrue(!place(test, block, lower, player, Direction.EAST).consumesAction(), "Placement checks clearance for the upper half");
		test.setBlock(top, Blocks.AIR);
		test.assertTrue(place(test, block, lower, player, Direction.EAST).consumesAction(), "The Imperial Door places through its item");
		var topPos = test.absolutePos(top);
		var state = test.getBlockState(top);
		test.assertTrue(state.is(block) && state.getValue(SlidingDoor.HALF) == DoubleBlockHalf.UPPER
				&& !state.getValue(SlidingDoor.OPEN) && !state.hasProperty(SlidingDoor.INSERT), "Its built-in panel starts closed with no insert property");
		var animation = (SlidingDoor.Animation) level.getBlockEntity(test.absolutePos(lower));
		var hit = new BlockHitResult(Vec3.atCenterOf(topPos), Direction.WEST, topPos, false);
		state.useWithoutItem(level, player, hit);
		test.assertTrue(test.getBlockState(top).getValue(SlidingDoor.OPEN), "Right-clicking the top opens both halves");
		test.runAfterDelay(4, () -> {
			float progress = animation.openness(0);
			test.assertTrue(progress > 0 && progress < 1, "The fixed panel animates");
			test.getBlockState(top).useWithoutItem(level, player, hit);
			test.assertTrue(!test.getBlockState(lower).getValue(SlidingDoor.OPEN)
					&& Math.abs(animation.openness(0) - progress) < 0.001F, "Reversing preserves the panel position");
			test.setBlock(top.east(), Blocks.REDSTONE_BLOCK);
			test.assertTrue(test.getBlockState(lower).getValue(SlidingDoor.OPEN), "The upper half responds to redstone");
			test.setBlock(top.east(), Blocks.AIR);
			test.assertTrue(!test.getBlockState(lower).getValue(SlidingDoor.OPEN), "Removing power closes the fixed panel");
			level.destroyBlock(topPos, true);
			test.assertBlockPresent(Blocks.AIR, lower);
			test.assertItemEntityCountIs(block.asItem(), lower, 3, 1);
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void paintGunColorsShareAnItemAndPersist(GameTestHelper test)
	{
		var level = test.getLevel();
		var registries = level.registryAccess();
		var items = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(GalaxiesItems.ITEMS_TAB);
		items.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, registries));

		var gun = DecorativeContent.PAINT_GUN;
		test.assertTrue(items.contains(gun.toStack()) && !gun.toStack().has(DecorativeContent.PAINT_COLOR.get()),
				"The unpainted item is available in PSWG Items");
		for (var color : DyeColor.values())
		{
			var stack = gun.toStack();
			stack.set(DecorativeContent.PAINT_COLOR.get(), color);
			test.assertTrue(items.contains(stack), "PSWG Items offers " + color);
			var restored = ItemStack.parse(registries, stack.save(registries)).orElseThrow();
			test.assertTrue(restored.is(gun.get()) && restored.get(DecorativeContent.PAINT_COLOR.get()) == color,
					"The same paint gun item restores color " + color);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void wideWorkstationsPlaceAndDropAsOne(GameTestHelper test)
	{
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var anchor = new BlockPos(2, 1, 2);
		var level = test.getLevel();
		test.setBlock(anchor.below(), Blocks.STONE);
		for (var block : List.<MultipartBlock<?>>of(BlasterWorkbench.BLOCK.get(), Sabers.FORGE.get()))
		{
			var stack = new ItemStack(block);
			var facing = Direction.EAST;
			if (block == Sabers.FORGE.get())
			{
				facing = Direction.WEST;
				stack.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(Map.of("facing", "west", "part", "1")));
			}
			var side = anchor.relative(facing.getCounterClockWise());
			test.setBlock(side, Blocks.STONE);
			test.assertTrue(!place(test, stack.copy(), anchor, player, Direction.WEST).consumesAction(), "An obstruction in the second cell refuses the whole workstation");
			test.assertBlockPresent(Blocks.AIR, anchor);
			test.setBlock(side, Blocks.WATER);

			test.assertTrue(place(test, stack.copy(), anchor, player, Direction.WEST).consumesAction(), "Both workstation halves place through the block item");
			test.assertBlockPresent(block, anchor);
			test.assertBlockPresent(block, side);
			test.assertValueEqual(block.partIndex(test.getBlockState(anchor)), 0, "An item state still places an anchor and one extension");
			var sideState = test.getBlockState(side);
			var sidePos = test.absolutePos(side);
			test.assertValueEqual(block.partIndex(sideState), 1, "The extension is a distinct block state");
			test.assertTrue(sideState.getValue(BlockStateProperties.WATERLOGGED), "The extension preserves its own water");
			test.assertTrue(level.getBlockEntity(sidePos) == null && sideState.getMenuProvider(level, sidePos) == level.getBlockEntity(test.absolutePos(anchor)),
					"Both halves open the anchor's only menu provider");

			level.destroyBlock(sidePos, true);
			test.assertBlockPresent(Blocks.AIR, anchor);
			test.assertBlockPresent(Blocks.WATER, side);
			test.assertItemEntityCountIs(block.asItem(), anchor, 3, 1);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void vaporatorReservesItsOriginalHeight(GameTestHelper test)
	{
		var level = test.getLevel();
		var block = LegacyUtilities.VAPORATOR.get();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var anchor = new BlockPos(2, 1, 2);
		var tip = anchor.above(8);
		// The shared GameTest template has a ceiling below the GX-8's antenna.
		for (int part = 0; part < block.partCount(); part++)
			test.setBlock(anchor.offset(block.eastFacingOffset(part)), Blocks.AIR);
		test.setBlock(anchor.below(), Blocks.STONE);
		test.setBlock(tip, Blocks.STONE);
		test.assertTrue(!place(test, block, anchor, player, Direction.WEST).consumesAction(), "The GX-8 checks clearance all the way to the antenna");
		test.assertBlockPresent(Blocks.AIR, anchor);
		test.setBlock(tip, Blocks.AIR);
		test.assertTrue(place(test, block, anchor, player, Direction.WEST).consumesAction(), "The original-size GX-8 places in clear space");

		var center = test.absolutePos(anchor);
		var machine = (MoistureVaporator.Inventory) level.getBlockEntity(center);
		for (int part = 0; part < block.partCount(); part++)
		{
			var pos = center.offset(block.eastFacingOffset(part));
			var state = level.getBlockState(pos);
			test.assertTrue(state.is(block) && block.partIndex(state) == part, "A GX-8 mesh section has its physical block");
			test.assertTrue(state.getMenuProvider(level, pos) == machine, "The GX-8 parts share one inventory");
		}
		machine.setItem(0, new ItemStack(Items.GLASS_BOTTLE));
		level.destroyBlock(test.absolutePos(tip), true);
		for (int part = 0; part < block.partCount(); part++)
			test.assertBlockPresent(Blocks.AIR, anchor.offset(block.eastFacingOffset(part)));
		test.assertItemEntityCountIs(block.asItem(), tip, 2, 1);
		test.assertItemEntityCountIs(Items.GLASS_BOTTLE, anchor, 2, 1);
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void kyberCrateRetainsItsInventoryAndSingleDrop(GameTestHelper test)
	{
		var level = test.getLevel();
		var block = LegacyConstruction.KYBER_CRATES.getFirst().get();
		var anchor = new BlockPos(2, 1, 2);
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		test.setBlock(anchor.below(), Blocks.STONE);
		test.assertTrue(place(test, block, anchor, player, Direction.WEST).consumesAction(), "Kyber crate places with both ends");
		var crate = (CorrugatedCrateBlockEntity) level.getBlockEntity(test.absolutePos(anchor));
		var end = test.absolutePos(anchor.south());
		var menu = (CorrugatedCrateMenu) level.getBlockState(end).getMenuProvider(level, end).createMenu(3, player.getInventory(), player);
		test.assertTrue(menu.getType() == Crates.KYBER_MENU.get() && menu.columns() == 13 && crate.getContainerSize() == 39,
				"Either end opens the 39-slot Kyber menu");
		crate.setItem(38, new ItemStack(Items.DIAMOND, 2));
		crate.loadWithComponents(crate.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
		test.assertValueEqual(crate.getItem(38).getCount(), 2, "The final Kyber slot survives reload");
		level.destroyBlock(end, true);
		for (var part : List.of(anchor, anchor.north(), anchor.south()))
			test.assertBlockPresent(Blocks.AIR, part);
		test.assertItemEntityCountIs(block.asItem(), anchor, 3, 1);
		test.assertItemEntityCountIs(Items.DIAMOND, anchor, 3, 2);
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void companionCrateAndMosEisleyBarrelUseTheCrateMenu(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var anchor = new BlockPos(2, 1, 2);
		var pos = test.absolutePos(anchor);
		test.setBlock(anchor.below(), Blocks.STONE);
		for (var id : List.of("companion_crate", "mos_eisley_barrel"))
		{
			var block = BuiltInRegistries.BLOCK.get(Galaxies.id(id));
			test.assertTrue(place(test, block, anchor, player, Direction.WEST).consumesAction(), id + " places through its existing item");
			var crate = (CorrugatedCrateBlockEntity) level.getBlockEntity(pos);
			var menu = (CorrugatedCrateMenu) level.getBlockState(pos).getMenuProvider(level, pos).createMenu(1, player.getInventory(), player);
			var items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
			test.assertTrue(menu.getType() == Crates.MENU.get() && items != null && items.getSlots() == 15,
					id + " provides the existing 15-slot menu and automation");
			items.insertItem(14, new ItemStack(Items.COPPER_INGOT), false);
			crate.loadWithComponents(crate.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
			test.assertTrue(menu.getSlot(14).getItem().is(Items.COPPER_INGOT), id + " keeps its contents in block entity data");
			level.destroyBlock(pos, true);
			test.assertItemEntityCountIs(block.asItem(), anchor, 2, 1);
		}
		test.assertItemEntityCountIs(Items.COPPER_INGOT, anchor, 2, 2);
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void doubleCompanionCrateSharesOneInventory(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var other = test.makeMockPlayer(GameType.SURVIVAL);
		var block = BuiltInRegistries.BLOCK.get(Galaxies.id("double_companion_crate"));
		var anchor = new BlockPos(3, 1, 3);
		var pos = test.absolutePos(anchor);
		var extension = pos.west();
		test.setBlock(anchor.below(), Blocks.STONE);
		test.assertTrue(place(test, block, anchor, player, Direction.SOUTH).consumesAction(), "The rotated double crate places both halves");
		var crate = (CorrugatedCrateBlockEntity) level.getBlockEntity(pos);
		var farHalf = level.getBlockState(extension).getMenuProvider(level, extension);
		var nearHalf = level.getBlockState(pos).getMenuProvider(level, pos);
		test.assertTrue(farHalf == crate && nearHalf == crate && level.getBlockEntity(extension) == null, "Both halves resolve the anchor inventory");
		var first = (CorrugatedCrateMenu) nearHalf.createMenu(1, player.getInventory(), player);
		var second = (CorrugatedCrateMenu) farHalf.createMenu(1, other.getInventory(), other);
		test.assertTrue(first.getType() == Crates.DOUBLE_COMPANION_MENU.get() && crate.getContainerSize() == 30,
				"The shared menu exposes 30 slots");

		var farItems = level.getCapability(Capabilities.ItemHandler.BLOCK, extension, Direction.UP);
		var nearItems = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.WEST);
		test.assertTrue(farItems != null && nearItems != null && farItems.getSlots() == 30 && nearItems.getSlots() == 30,
				"Automation reaches the shared inventory from both halves");
		farItems.insertItem(0, new ItemStack(Items.IRON_INGOT, 3), false);
		nearItems.insertItem(29, new ItemStack(Items.DIAMOND, 2), false);
		test.assertTrue(first.getSlot(0).getItem().is(Items.IRON_INGOT) && second.getSlot(29).getItem().is(Items.DIAMOND),
				"Both menus see the same inserts");
		first.quickMoveStack(player, 0);
		test.assertTrue(second.getSlot(0).getItem().isEmpty() && player.getInventory().countItem(Items.IRON_INGOT) == 3,
				"A shift-click updates the opposite half without duplicating the stack");
		crate.loadWithComponents(crate.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
		test.assertValueEqual(second.getSlot(29).getItem().getCount(), 2, "The final slot survives save and reload");

		level.destroyBlock(extension, true);
		test.assertBlockPresent(Blocks.AIR, anchor);
		test.assertTrue(!first.stillValid(player) && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP) == null,
				"Removing the extension closes access to both halves");
		test.assertItemEntityCountIs(block.asItem(), anchor, 3, 1);
		test.assertItemEntityCountIs(Items.DIAMOND, anchor, 3, 2);
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void restoredBlocksHaveRecipesAndInteract(GameTestHelper test)
	{
		var level = test.getLevel();
		for (String name : List.of("orange_kyber_crate", "gray_kyber_crate", "black_kyber_crate", "toolbox", "desh_barrel", "large_pipe",
				"air_vent", "red_hangar_light", "blue_hangar_light", "light_fixture"))
			test.assertTrue(level.getRecipeManager().byKey(Galaxies.id("tarkin/" + name)).isPresent(), "Original crafting recipe for " + name);

		var pos = new BlockPos(2, 1, 2);
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var scaffold = LegacyConstruction.SCAFFOLD.get();
		test.setBlock(pos.below(), Blocks.STONE);
		test.assertTrue(place(test, scaffold, pos, player, Direction.WEST).consumesAction(), "A scaffold places on a solid base");
		player.setShiftKeyDown(true);
		test.assertTrue(place(test, scaffold, pos.above(), player, Direction.WEST).consumesAction(), "A scaffold can be extended vertically");
		player.setShiftKeyDown(false);
		test.assertValueEqual(test.getBlockState(pos.above()).getValue(ScaffoldingBlock.DISTANCE), 0, "Metal scaffold carries support upward");

		var fixture = LegacyConstruction.LIGHT_FIXTURE.get();
		test.setBlock(pos.east(), fixture);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		test.useBlock(pos.east(), player);
		test.assertValueEqual(test.getBlockState(pos.east()).getValue(ImperialLighting.Fixture.BRIGHTNESS), 1, "A fixture cycles from 15 to 5");
		test.setBlock(pos.east(2), Blocks.REDSTONE_BLOCK);
		test.assertTrue(!test.getBlockState(pos.east()).getValue(BlockStateProperties.LIT), "Power extinguishes the inverted fixture");

		var grate = BuiltInRegistries.BLOCK.get(Galaxies.id("imperial_grate_1"));
		test.setBlock(pos.west(), grate);
		test.useBlock(pos.west(), player);
		test.assertTrue(test.getBlockState(pos.west()).getValue(BlockStateProperties.OPEN), "Imperial metal grates can open by hand");

		var pipe = LegacyConstruction.LARGE_PIPE.get();
		var first = pos.south().west();
		var second = pos.south();
		test.setBlock(first, pipe);
		test.setBlock(second.below(), Blocks.STONE);
		test.assertTrue(place(test, pipe, second, player, Direction.WEST).consumesAction(), "A neighboring pipe places against the first pipe");
		test.assertTrue(test.getBlockState(first).getValue(PipeBlock.EAST) && test.getBlockState(second).getValue(PipeBlock.WEST), "Adjacent pipes link their facing ports");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		test.useBlock(second, player);
		test.assertTrue(test.getBlockState(second).getValue(PipeBlock.NORTH), "An empty-hand click opens the chosen pipe port");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void slidingDoorReversesInFlight(GameTestHelper test)
	{
		var block = LegacyUtilities.SLIDING_DOOR.get();
		var anchor = new BlockPos(2, 1, 2);
		var pos = test.absolutePos(anchor);
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		test.setBlock(anchor.below(), Blocks.STONE);
		test.assertTrue(place(test, block, anchor, player, Direction.EAST).consumesAction(), "Sliding door frame places both halves");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(Galaxies.id("blue_door_insert"))));
		test.useBlock(anchor.above(), player);
		var door = (SlidingDoor.Animation) level.getBlockEntity(pos);
		test.assertValueEqual(door.openness(0), 0F, "The insert starts closed");
		test.useBlock(anchor, player);
		test.runAfterDelay(3, () -> {
			float progress = door.openness(0);
			test.assertTrue(progress > 0 && progress < 1, "The panel passes through intermediate positions");
			test.useBlock(anchor.above(), player);
			test.assertValueEqual(door.openness(0), progress, "Reversing from the upper half keeps the current panel position");
		});
		test.runAfterDelay(14, () -> {
			test.assertValueEqual(door.openness(0), 0F, "The reversed panel closes fully");
			test.succeed();
		});
	}

	private ConstructionGameTests() {}
}
