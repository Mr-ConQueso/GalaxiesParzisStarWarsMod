package dev.pswg.gametest;

import com.mojang.authlib.GameProfile;
import dev.pswg.Galaxies;
import dev.pswg.blockEntity.CorrugatedCrateBlockEntity;
import dev.pswg.gadgets.signals.Radio;
import dev.pswg.gadgets.signals.SignalGadgets;
import dev.pswg.gadgets.signals.SignalMenu;
import dev.pswg.mobs.Creatures;
import dev.pswg.structure.DerelictContainer;
import dev.pswg.structure.DerelictContainerPiece;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(Galaxies.MODID)
@PrefixGameTestTemplate(false)
public final class SignalGameTests
{
	private SignalGameTests() {}

	@GameTest(template = "port_test_empty")
	public static void derelictSignalCratesLinkAcrossRotationsAndChunks(GameTestHelper test)
	{
		var level = test.getLevel();
		var manager = level.getStructureManager();
		var template = manager.get(DerelictContainer.KEY.location()).orElseThrow();
		var markers = template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.STRUCTURE_BLOCK);
		var log = markers.stream().filter(marker -> "commtech_log".equals(marker.nbt().getString("metadata"))).findFirst().orElseThrow().pos();
		var cache = markers.stream().filter(marker -> "salvage_signal".equals(marker.nbt().getString("metadata"))).findFirst().orElseThrow().pos();
		var base = new ChunkPos(test.absolutePos(BlockPos.ZERO));
		var reader = player(test, "Reader", test.absolutePos(new BlockPos(2, 1, 2)));

		for (var rotation : Rotation.values())
		{
			var logOffset = StructureTemplate.transform(log, Mirror.NONE, rotation, BlockPos.ZERO);
			var cacheOffset = StructureTemplate.transform(cache, Mirror.NONE, rotation, BlockPos.ZERO);
			var offset = cacheOffset.subtract(logOffset);
			int x = offset.getX() >= 0 ? base.getMaxBlockX() : base.getMinBlockX();
			int z = offset.getZ() >= 0 ? base.getMaxBlockZ() : base.getMinBlockZ();
			var logPos = new BlockPos(x, test.absolutePos(BlockPos.ZERO).getY() + 16 + 8 * rotation.ordinal(), z);
			var cachePos = logPos.offset(offset);
			var origin = logPos.subtract(logOffset);
			test.assertTrue(!new ChunkPos(logPos).equals(new ChunkPos(cachePos)), "The markers lie in different chunks");

			var piece = new DerelictContainerPiece(manager, origin, rotation);
			var generator = level.getChunkSource().getGenerator();
			for (var target : List.of(cachePos, logPos))
			{
				level.getChunkAt(target);
				piece.postProcess(level, level.structureManager(), generator, RandomSource.create(123),
						BoundingBox.fromCorners(target, target), new ChunkPos(target), origin);
			}

			var logCrate = (CorrugatedCrateBlockEntity) level.getBlockEntity(logPos);
			var cacheCrate = (CorrugatedCrateBlockEntity) level.getBlockEntity(cachePos);
			var chip = logCrate.getItem(0);
			var recording = chip.get(SignalGadgets.RECORDING.get());
			test.assertTrue(recording != null && !recording.decoded(), "The Imperial log is encoded");
			test.assertValueEqual(recording.signature().target().left(), Optional.of(GlobalPos.of(level.dimension(), cachePos)),
					"The log points to the rotated cache");
			test.assertTrue(logCrate.getItem(1).is(SignalGadgets.READER.get()) && logCrate.getItem(2).is(SignalGadgets.FOB.get()),
					"The log crate contains both tools");
			reader.setPos(Vec3.atCenterOf(logPos).add(0, 0, 1));
			test.assertValueEqual(SignalGadgets.resolve(reader, recording.signature()), Optional.of(Vec3.atCenterOf(cachePos)),
					"The placed cache broadcasts at the recorded position");

			int comlinkSlot = -1;
			for (int slot = 0; slot < cacheCrate.getContainerSize(); slot++)
				if (cacheCrate.getItem(slot).is(SignalGadgets.COMMLINK.get()))
					comlinkSlot = slot;
			test.assertTrue(comlinkSlot >= 0, "Opening the salvage crate yields a Commlink");
			cacheCrate.removeItemNoUpdate(comlinkSlot);
			var saved = cacheCrate.saveWithFullMetadata(level.registryAccess());
			var restored = new CorrugatedCrateBlockEntity(cachePos, cacheCrate.getBlockState());
			restored.loadWithComponents(saved, level.registryAccess());
			test.assertTrue(restored.getPersistentData().getBoolean(SignalGadgets.CACHE_MARKER)
					&& restored.getLootTable() == null && restored.getItem(comlinkSlot).isEmpty(),
					"An opened cache stays looted and keeps its signal after loading");
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void fieldScanAndFobKeepOnePersistentSignature(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = player(test, "Tracker", test.absolutePos(new BlockPos(2, 1, 2)));
		var worrt = Creatures.WORRT.get().create(level);
		worrt.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(3, 1, 2))));
		worrt.setNoAi(true);
		level.addFreshEntity(worrt);
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SignalGadgets.READER.get()));
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SignalGadgets.CHIP.get(), 3));
		test.assertTrue(!SignalGadgets.scan(player, InteractionHand.OFF_HAND, player), "Players cannot be scanned");
		test.assertTrue(SignalGadgets.scan(player, InteractionHand.OFF_HAND, worrt), "The Reader scans an eligible creature");

		var chip = player.getOffhandItem();
		var recording = chip.get(SignalGadgets.RECORDING.get());
		test.assertValueEqual(chip.getCount(), 1, "The Reader records on one chip");
		test.assertValueEqual(player.getInventory().countItem(SignalGadgets.CHIP.get()), 3, "All three chips remain");
		test.assertValueEqual(recording.signature().target().right(), Optional.of(worrt.getUUID()), "The signature identifies one creature");
		test.assertTrue(recording.decoded(), "A field recording is ready to copy");

		var legacyStack = new ItemStack(SignalGadgets.FOB.get(), 3);
		player.setItemInHand(InteractionHand.MAIN_HAND, legacyStack);
		legacyStack.use(level, player, InteractionHand.MAIN_HAND);
		var fob = player.getMainHandItem();
		test.assertValueEqual(fob.getCount(), 1, "Binding affects one fob from an old stack");
		test.assertValueEqual(player.getInventory().countItem(SignalGadgets.FOB.get()), 3, "Binding preserves the other fobs");
		var restored = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) fob.save(level.registryAccess()));
		var signature = restored.get(SignalGadgets.BINDING.get());
		test.assertValueEqual(signature, recording.signature(), "The binding survives serialization");
		test.assertValueEqual(SignalGadgets.resolve(player, signature), Optional.of(worrt.getBoundingBox().getCenter()),
				"The fob resolves the loaded creature");
		worrt.setPos(worrt.position().add(1, 0, 0));
		test.assertValueEqual(SignalGadgets.resolve(player, signature), Optional.of(worrt.getBoundingBox().getCenter()),
				"The fob follows the same creature when it moves");
		var start = player.position();
		player.setPos(start.add(140, 0, 0));
		test.assertTrue(SignalGadgets.resolve(player, signature).isEmpty(), "Targets beyond 128 blocks lose signal");
		player.setPos(start);
		worrt.discard();
		test.assertTrue(SignalGadgets.resolve(player, signature).isEmpty(), "A removed target loses signal");

		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		fob.use(level, player, InteractionHand.MAIN_HAND);
		test.assertTrue(!player.getMainHandItem().has(SignalGadgets.BINDING.get()), "Sneak-use clears the fob");
		for (String recipe : List.of("c1_personal_commlink", "commtech_reader", "tracking_fob", "commtech_chip"))
			test.assertTrue(level.getRecipeManager().byKey(Galaxies.id(recipe)).isPresent(), "Loaded recipe " + recipe);
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void readerMenuValidatesHandAndDecodesOneChip(GameTestHelper test)
	{
		var player = player(test, "Decoder", test.absolutePos(new BlockPos(2, 1, 2)));
		var data = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
		data.writeEnum(InteractionHand.OFF_HAND);
		data.writeBoolean(true);
		var tech = new ItemStack(SignalGadgets.READER.get());
		var chip = SignalGadgets.imperialLog(GlobalPos.of(test.getLevel().dimension(), player.blockPosition().above()));
		player.setItemInHand(InteractionHand.OFF_HAND, tech);
		player.setItemInHand(InteractionHand.MAIN_HAND, chip);
		var menu = new SignalMenu(1, player.getInventory(), data);
		data.release();
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		test.assertTrue(!menu.clickMenuButton(player, 0), "A stale menu cannot decode the chip");
		player.setItemInHand(InteractionHand.OFF_HAND, tech);
		test.assertTrue(menu.clickMenuButton(player, 0) && chip.get(SignalGadgets.RECORDING.get()).decoded(),
				"The Reader decodes a valid held chip from the offhand");
		test.assertTrue(!menu.clickMenuButton(player, 0), "The decode action is idempotent");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void comlinkConsentRevocationAndWaypointPersist(GameTestHelper test)
	{
		var sender = player(test, "Sender", test.absolutePos(new BlockPos(2, 1, 2)));
		var receiver = player(test, "Receiver", test.absolutePos(new BlockPos(3, 1, 2)));
		sender.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SignalGadgets.COMMLINK.get()));
		receiver.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SignalGadgets.COMMLINK.get()));
		test.assertTrue(!Radio.accept(receiver, sender), "A receiver cannot accept a nonexistent invite");
		test.assertTrue(Radio.offer(sender, receiver) && !Radio.paired(sender, receiver), "An offer alone grants no access");
		test.assertTrue(Radio.accept(receiver, sender) && Radio.paired(sender, receiver), "Acceptance grants mutual access");
		var waypoint = GlobalPos.of(test.getLevel().dimension(), sender.blockPosition());
		Radio.saveWaypoint(sender, Optional.of(waypoint));
		var restored = player(test, sender.getGameProfile(), sender.blockPosition());
		restored.load(sender.saveWithoutId(new CompoundTag()));
		test.assertTrue(Radio.paired(restored, receiver), "Contacts persist across player reload");
		test.assertValueEqual(Radio.personalWaypoint(restored), Optional.of(waypoint), "The personal waypoint persists");
		Radio.remove(sender, receiver.getUUID());
		test.assertTrue(!Radio.paired(sender, receiver), "One player can revoke mutual access");
		test.succeed();
	}

	private static ServerPlayer player(GameTestHelper test, String name, BlockPos position)
	{
		return player(test, new GameProfile(UUID.randomUUID(), name), position);
	}

	private static ServerPlayer player(GameTestHelper test, GameProfile profile, BlockPos position)
	{
		var level = test.getLevel();
		var player = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
		new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), player,
				CommonListenerCookie.createInitial(profile, false));
		player.setPos(Vec3.atBottomCenterOf(position));
		return player;
	}
}
