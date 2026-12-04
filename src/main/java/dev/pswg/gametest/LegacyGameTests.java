package dev.pswg.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import dev.pswg.Galaxies;
import dev.pswg.GalaxiesConfig;
import dev.pswg.blasters.BlasterBolt;
import dev.pswg.blasters.BlasterDefinition;
import dev.pswg.blasters.BlasterItem;
import dev.pswg.blasters.BlasterNetwork;
import dev.pswg.blasters.BlasterState;
import dev.pswg.blasters.BlasterWorkbench;
import dev.pswg.blasters.Blasters;
import dev.pswg.blasters.LegacyBlaster.FiringMode;
import dev.pswg.container.GalaxiesBlocks;
import dev.pswg.container.GalaxiesItems;
import dev.pswg.gadgets.Demolitions;
import dev.pswg.gadgets.GadgetCharge;
import dev.pswg.gadgets.SmokeCloud;
import dev.pswg.jetpacks.JetpackNetwork;
import dev.pswg.jetpacks.Jetpacks;
import dev.pswg.mobs.Creatures;
import dev.pswg.mobs.AnimatedCreature;
import dev.pswg.mobs.Astromech;
import dev.pswg.mobs.Worrt;
import dev.pswg.rendering.p3d.P3dModel;
import dev.pswg.rendering.p3d.P3dResources;
import dev.pswg.sabers.SaberForge;
import dev.pswg.sabers.SaberItem;
import dev.pswg.sabers.SaberNetwork;
import dev.pswg.sabers.Sabers;
import dev.pswg.sabers.ThrownSaber;
import dev.pswg.species.Species;
import dev.pswg.species.SpeciesActor;
import dev.pswg.species.SpeciesItems;
import dev.pswg.species.SpeciesNetwork;
import dev.pswg.utilities.CreatureCage;
import dev.pswg.utilities.LegacyUtilities;
import dev.pswg.utilities.MoistureVaporator;
import dev.pswg.utilities.PowerCoupling;
import dev.pswg.utilities.SlidingDoor;
import dev.pswg.vehicles.Ship;
import dev.pswg.vehicles.VehicleNetwork;
import dev.pswg.vehicles.Vehicles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@GameTestHolder(Galaxies.MODID)
@PrefixGameTestTemplate(false)
public final class LegacyGameTests
{
	private static ServerPlayer serverPlayer(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "legacy-test"), ClientInformation.createDefault());
		player.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(2, 1, 2))));
		return player;
	}

	@GameTest(template = "port_test_empty")
	public static void droidEggsSpawnTheirVariantsAndWorrtsLoad(GameTestHelper test)
	{
		var level = test.getLevel();
		var floor = new BlockPos(2, 0, 2);
		test.setBlock(floor, Blocks.STONE);
		var clicked = test.absolutePos(floor);
		var start = Vec3.atBottomCenterOf(clicked.above());
		var bounds = new AABB(clicked.above());
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(start.add(0, 0, -2));
		var hit = new BlockHitResult(start, Direction.UP, clicked, false);
		var presets = List.of("r2d2", "r2q5", "r2kp", "r2r7", "r2y10", "qtkt");
		for (int index = 0; index < Creatures.DROIDS.size(); index++)
		{
			var droid = Creatures.DROIDS.get(index);
			var stack = new ItemStack(droid.egg().get());
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			test.assertTrue(stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction() && stack.isEmpty(),
					"Using a droid spawn egg consumes it in survival");
			var spawned = level.getEntities(droid.type().get(), bounds, entity -> true);
			test.assertValueEqual(spawned.size(), 1, "The egg spawns the matching droid entity type");
			test.assertValueEqual(spawned.getFirst().paint().paintPreset(), presets.get(index), "The spawned droid keeps its livery");
			spawned.getFirst().discard();
		}

		var source = level.getServer().createCommandSourceStack().withLevel(level).withPosition(start).withSuppressedOutput();
		level.getServer().getCommands().performPrefixedCommand(source, "summon pswg:worrt ~ ~ ~");
		var worrts = level.getEntities(Creatures.WORRT.get(), bounds, entity -> true);
		test.assertValueEqual(worrts.size(), 1, "The Worrt can be summoned through the NBT load path");
		var worrt = worrts.getFirst();
		test.assertValueEqual(worrt.getMaxHealth(), 4F, "The Worrt keeps its original health");
		test.assertValueEqual(worrt.getAttributeValue(Attributes.MOVEMENT_SPEED), 1D, "The Worrt keeps its original movement speed");
		var restored = Creatures.WORRT.get().create(level);
		restored.load(worrt.saveWithoutId(new CompoundTag()));
		test.assertTrue(restored.getAttribute(Attributes.ATTACK_DAMAGE) != null, "Rabbit's variant loader has its required attribute");
		worrt.discard();
		var egg = new ItemStack(BuiltInRegistries.ITEM.get(Galaxies.id("spawn_worrt")));
		player.setItemInHand(InteractionHand.MAIN_HAND, egg);
		test.assertTrue(egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction() && egg.isEmpty(),
				"The Worrt egg also spawns and consumes one item");
		test.assertValueEqual(level.getEntitiesOfClass(Worrt.class, bounds).size(), 1, "The egg spawns one Worrt");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void vehiclePermissionGatesBoarding(GameTestHelper test)
	{
		var permission = GalaxiesConfig.VEHICLE_PERMISSION_LEVEL.getAsInt();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var ship = Vehicles.type(Vehicles.Kind.X_WING).create(test.getLevel());
		ship.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(2, 1, 2))));
		try
		{
			GalaxiesConfig.VEHICLE_PERMISSION_LEVEL.set(2);
			ship.interact(player, InteractionHand.MAIN_HAND);
			test.assertTrue(player.getVehicle() == null, "A non-operator cannot board when the server requires operator permissions");
			GalaxiesConfig.VEHICLE_PERMISSION_LEVEL.set(0);
			ship.interact(player, InteractionHand.MAIN_HAND);
			test.assertTrue(player.getVehicle() == ship, "Level zero permits the same player to board");
		}
		finally
		{
			player.stopRiding();
			ship.discard();
			GalaxiesConfig.VEHICLE_PERMISSION_LEVEL.set(permission);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void blasterDamageRespectsServerOptions(GameTestHelper test)
	{
		var level = test.getLevel();
		var shooter = serverPlayer(test);
		var glass = new BlockPos(3, 2, 2);
		var start = Vec3.atCenterOf(test.absolutePos(glass)).add(-2, 0, 0);
		boolean destruction = GalaxiesConfig.ALLOW_DESTRUCTION.isTrue();
		boolean nonliving = GalaxiesConfig.ALLOW_BLASTER_NONLIVING_DAMAGE.isTrue();
		try
		{
			test.setBlock(glass, Blocks.GLASS);
			GalaxiesConfig.ALLOW_DESTRUCTION.set(false);
			hitWithLegacyBolt(level, shooter, start);
			test.assertBlockPresent(Blocks.GLASS, glass);
			GalaxiesConfig.ALLOW_DESTRUCTION.set(true);
			hitWithLegacyBolt(level, shooter, start);
			test.assertBlockPresent(Blocks.AIR, glass);

			var stand = test.spawn(EntityType.ARMOR_STAND, glass.below());
			GalaxiesConfig.ALLOW_BLASTER_NONLIVING_DAMAGE.set(false);
			hitWithLegacyBolt(level, shooter, start);
			test.assertTrue(stand.isAlive(), "The bolt leaves the armor stand intact when nonliving damage is disabled");
			GalaxiesConfig.ALLOW_BLASTER_NONLIVING_DAMAGE.set(true);
			hitWithLegacyBolt(level, shooter, start);
			test.assertTrue(!stand.isAlive(), "The bolt can break the armor stand when nonliving damage is enabled");
		}
		finally
		{
			GalaxiesConfig.ALLOW_DESTRUCTION.set(destruction);
			GalaxiesConfig.ALLOW_BLASTER_NONLIVING_DAMAGE.set(nonliving);
		}
		test.succeed();
	}

	private static void hitWithLegacyBolt(net.minecraft.server.level.ServerLevel level, ServerPlayer shooter, Vec3 start)
	{
		var bolt = Blasters.BOLT.get().create(level);
		bolt.launchFrom(shooter, start, new Vec3(1, 0, 0), 8F, 10, true);
		var data = bolt.saveWithoutId(new CompoundTag());
		data.putFloat("Falloff", 5F);
		bolt.load(data);
		bolt.tick();
	}

	@GameTest(template = "port_test_empty")
	public static void legacyBlastersLoadAndUsePowerPacksAndOriginalModes(GameTestHelper test) throws IOException
	{
		var level = test.getLevel();
		test.assertValueEqual(Blasters.PRESETS.size() - Blasters.ARCHIVE_PRESETS.size(), 17, "Every master blaster is registered");
		for (var entry : Blasters.PRESETS.entrySet())
		{
			var stack = entry.getValue().toStack();
			var definition = BlasterItem.definition(level, stack);
			test.assertTrue(definition != null && definition.legacy().isPresent() && !definition.legacy().get().modes().isEmpty(), "Loaded " + entry.getKey());
			try (var model = LegacyGameTests.class.getResourceAsStream("/assets/pswg/models/item/blaster/" + entry.getKey().getPath() + ".p3d"))
			{
				test.assertTrue(model != null && !P3dModel.read(model, true).roots().isEmpty(), "Original mesh " + entry.getKey());
			}
		}
		var player = serverPlayer(test);
		var stack = Blasters.PRESETS.get(Galaxies.id("dl44")).toStack();
		player.setItemInHand(InteractionHand.OFF_HAND, stack);
		stack.set(Blasters.SERIAL.get(), 32L);
		var press = new BlasterNetwork.Action(InteractionHand.OFF_HAND, BlasterNetwork.Input.PRESS, 32L);
		var definition = BlasterItem.definition(level, stack);
		BlasterNetwork.handleAction(player, press);
		test.assertValueEqual(BlasterItem.state(stack).lastFired(), 0L, "An empty blaster dry-fires");
		player.getInventory().setItem(15, Blasters.SMALL_POWER_PACK.toStack(2));
		stack.set(Blasters.STATE.get(), BlasterState.DEFAULT);
		BlasterNetwork.handleAction(player, press);
		test.assertValueEqual(player.getInventory().getItem(15).getCount(), 1, "Reload consumes one power pack");
		int capacity = Math.min(75, definition.legacy().get().mechanics().magazine());
		test.assertValueEqual(stack.get(Blasters.AMMO.get()), capacity - 1, "The magazine loses exactly one round");
		long now = level.getGameTime();
		var bolts = level.getEntitiesOfClass(BlasterBolt.class, new AABB(player.blockPosition()).inflate(5));
		test.assertValueEqual(bolts.size(), 1, "A semi-automatic press launches one tracked bolt");
		test.assertValueEqual(bolts.getFirst().color(), definition.legacy().get().beam().color(), "The bolt uses the original preset color");
		test.assertValueEqual(bolts.getFirst().mode(), FiringMode.SEMI_AUTOMATIC, "The bolt uses the original firing mode");
		((BlasterItem) stack.getItem()).use(level, player, InteractionHand.OFF_HAND);
		test.assertTrue(BlasterItem.state(stack).isAiming(), "Offhand aiming enters ADS");
		BlasterNetwork.handleAction(player, new BlasterNetwork.Action(InteractionHand.OFF_HAND, BlasterNetwork.Input.PATROL, 32L));
		test.assertTrue(player.getData(Blasters.PATROL) && !BlasterItem.state(stack).isAiming(), "Patrol lowers the gun and clears ADS");
		BlasterNetwork.handleAction(player, new BlasterNetwork.Action(InteractionHand.OFF_HAND, BlasterNetwork.Input.VENT, 32L));
		test.assertValueEqual(BlasterItem.state(stack).mode(), BlasterState.Mode.REQUESTED_BYPASS, "Manual vent keeps its original cooling mode");
		float heat = BlasterItem.heat(stack, definition, now, 0);
		test.assertTrue(heat > 0 && BlasterItem.heat(stack, definition, now + 150, 0) == 0, "Venting drains the legacy heat pool");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void archivedBlastersHaveDistinctProfilesAndGripSockets(GameTestHelper test) throws IOException
	{
		var level = test.getLevel();
		var damage = new HashSet<Float>();
		var reloadTimes = new HashSet<Integer>();
		int supportGrips = 0;
		for (var name : Blasters.ARCHIVE_PRESETS)
		{
			var stack = Blasters.PRESETS.get(Galaxies.id(name)).toStack();
			var definition = BlasterItem.definition(level, stack);
			var encoded = BlasterDefinition.CODEC.encodeStart(JsonOps.INSTANCE, definition).getOrThrow();
			test.assertValueEqual(BlasterDefinition.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow(), definition, name + " definition round trip");
			var profile = definition.reload().orElseThrow();
			test.assertTrue(reloadTimes.add(profile.ticks()) && damage.add(definition.stats().damage()), name + " has unique timing and damage");
			test.assertTrue(BuiltInRegistries.ITEM.containsKey(profile.ammo()), name + " has registered ammunition");
			test.assertTrue(BuiltInRegistries.ITEM.get(Galaxies.id(name + "_replica")) == stack.getItem(),
					name + " resolves its old registry ID to the playable stack");
			try (var stream = LegacyGameTests.class.getResourceAsStream("/assets/pswg/models/item/blaster/" + name + ".p3d"))
			{
				var mesh = P3dModel.read(stream, true);
				var muzzle = mesh.transform("muzzle_flash");
				test.assertTrue(muzzle != null && Math.abs(muzzle.m32() - mesh.modelBounds().minZ) < 0.02,
						name + " has a forward muzzle seated at the barrel");
				boolean hasSupport = mesh.transform("support_grip") != null;
				test.assertTrue(hasSupport != definition.legacy().orElseThrow().oneHanded(), name + " grip matches its profile");
				if (hasSupport)
					supportGrips++;
			}
		}
		test.assertValueEqual(reloadTimes.size(), 15, "All fifteen models are playable");
		test.assertValueEqual(supportGrips, 11, "Eleven blasters have a support grip");
		test.assertTrue(BuiltInRegistries.ITEM.get(Galaxies.id("a280c_replica")) == Blasters.PRESETS.get(Galaxies.id("a280")).get(),
				"The duplicate A280C is an alias of the A-280");

		var savedReplica = new CompoundTag();
		savedReplica.putString("id", "pswg:westar_35_replica");
		savedReplica.putInt("count", 2);
		var restored = ItemStack.parse(level.registryAccess(), savedReplica).orElseThrow();
		var player = serverPlayer(test);
		player.setItemInHand(InteractionHand.MAIN_HAND, restored);
		restored.getItem().inventoryTick(restored, level, player, 0, true);
		test.assertTrue(restored.is(Blasters.PRESETS.get(Galaxies.id("westar_35")).get()) && restored.getCount() == 1
				&& player.getInventory().countItem(restored.getItem()) == 2, "Saved replica stacks separate into working blasters");
		var smallPack = CraftingInput.of(2, 1, List.of(new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.REDSTONE)));
		var heavyPack = CraftingInput.of(3, 1, List.of(Blasters.SMALL_POWER_PACK.toStack(), Blasters.SMALL_POWER_PACK.toStack(),
				new ItemStack(Items.IRON_INGOT)));
		for (var input : List.of(smallPack, heavyPack))
		{
			var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
			var wanted = input == smallPack ? Blasters.SMALL_POWER_PACK : Blasters.HEAVY_POWER_PACK;
			test.assertTrue(recipe.value().assemble(input, level.registryAccess()).is(wanted.get()), "Survival can craft " + wanted.getId());
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void archivedBlasterReloadsWithCorrectAmmoAndKeepsItsTimer(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = serverPlayer(test);
		var stack = Blasters.PRESETS.get(Galaxies.id("z_6")).toStack();
		var definition = BlasterItem.definition(level, stack);
		player.setItemInHand(InteractionHand.OFF_HAND, stack);
		stack.set(Blasters.SERIAL.get(), 91L);
		var reload = new BlasterNetwork.Action(InteractionHand.OFF_HAND, BlasterNetwork.Input.RELOAD, 91L);
		var press = new BlasterNetwork.Action(InteractionHand.OFF_HAND, BlasterNetwork.Input.PRESS, 91L);
		player.getInventory().setItem(12, Blasters.SMALL_POWER_PACK.toStack(2));
		BlasterNetwork.handleAction(player, reload);
		test.assertTrue(!stack.has(Blasters.RELOAD_END.get()) && player.getInventory().getItem(12).getCount() == 2, "Wrong pack cannot reload");
		player.getInventory().setItem(13, Blasters.HEAVY_POWER_PACK.toStack(2));
		BlasterNetwork.handleAction(player, new BlasterNetwork.Action(InteractionHand.OFF_HAND, BlasterNetwork.Input.RELOAD, 90L));
		test.assertTrue(!stack.has(Blasters.RELOAD_END.get()), "Stale serial cannot reload");
		BlasterNetwork.handleAction(player, press);
		int ticks = definition.reload().orElseThrow().ticks();
		test.assertValueEqual(stack.get(Blasters.RELOAD_END.get()), level.getGameTime() + ticks, "Empty trigger starts the Z-6 timer");
		BlasterNetwork.handleAction(player, press);
		BlasterNetwork.handleAction(player, reload);
		test.assertTrue(BlasterItem.state(stack).lastFired() == 0L && player.getInventory().getItem(13).getCount() == 1,
				"An active reload consumes only one pack and prevents firing");
		var restored = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
		player.setItemInHand(InteractionHand.OFF_HAND, restored);
		test.assertValueEqual(restored.get(Blasters.RELOAD_END.get()), stack.get(Blasters.RELOAD_END.get()), "Reload survives stack save and load");
		test.runAfterDelay(ticks, () -> {
			BlasterNetwork.handleAction(player, press);
			test.assertValueEqual(restored.get(Blasters.AMMO.get()), definition.legacy().orElseThrow().mechanics().magazine() - 1,
					"Reload completion fills the magazine and the shot uses one round");
			var bolt = level.getEntitiesOfClass(BlasterBolt.class, player.getBoundingBox().inflate(2), entity -> entity.getOwner() == player)
					.stream().findFirst().orElseThrow();
			test.assertValueEqual(bolt.saveWithoutId(new CompoundTag()).getFloat("Damage"), definition.stats().damage(),
					"The fired bolt carries the authored damage");
			BlasterNetwork.handleAction(player, reload);
			test.assertTrue(BlasterItem.reloading(restored, level.getGameTime()) && player.getInventory().getItem(13).isEmpty(),
					"Manual reload accepts a partial magazine");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void scopeWorkbenchAndLightsaberForgeRoundTrip(GameTestHelper test) throws IOException
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var pos = new BlockPos(2, 1, 2);
		player.setPos(Vec3.atBottomCenterOf(test.absolutePos(pos.east())));
		test.setBlock(pos, BlasterWorkbench.BLOCK.get());
		var bench = (BlasterWorkbench) level.getBlockEntity(test.absolutePos(pos));
		var gun = Blasters.PRESETS.get(Galaxies.id("dlt19")).toStack();
		bench.setItem(0, gun);
		var menu = (BlasterWorkbench.Menu) bench.createMenu(4, player.getInventory(), player);
		var scope = Galaxies.id("dlt19/scope_x");
		var original = gun.copy();
		var preview = original.copy();
		test.assertTrue(BlasterWorkbench.toggleAttachment(preview, menu.definition(), scope), "A scope can be staged");
		test.assertTrue(ItemStack.matches(original, bench.getItem(0)), "Staging leaves the live stack untouched");
		var staged = BlasterItem.attachments(preview, menu.definition());
		test.assertTrue(!menu.build(player, original, staged), "A closed menu rejects workbench edits");
		player.containerMenu = menu;
		var invalid = new Blasters.EquippedAttachments(staged.hud(), Map.of(Galaxies.id("invalid_slot"), scope));
		test.assertTrue(!menu.build(player, original, invalid), "The server rejects illegal slot mappings");
		test.assertTrue(menu.build(player, original, staged), "Build fits the staged scope");
		test.assertTrue(!menu.build(player, original, staged), "A stale preview cannot overwrite a newer build");
		var ee3 = Blasters.PRESETS.get(Galaxies.id("ee3")).toStack();
		var ee3Definition = BlasterItem.definition(level, ee3);
		var stock = Galaxies.id("ee3/stock_metal");
		test.assertTrue(BlasterWorkbench.toggleAttachment(ee3, ee3Definition, stock)
						&& BlasterWorkbench.toggleAttachment(ee3, ee3Definition, stock)
						&& BlasterItem.attachments(ee3, ee3Definition).applied().containsValue(Galaxies.id("ee3/stock_wood")),
				"Removing a staged alternate in a required slot restores the original default");
		var data = bench.saveWithoutMetadata(level.registryAccess());
		bench.loadWithComponents(data, level.registryAccess());
		test.assertTrue(BlasterItem.hasFunction(bench.getItem(0), menu.definition(), "sniper_scope"), "The fitted scope survives block-entity reload");

		test.assertValueEqual(Sabers.ITEMS_BY_HILT.size(), 23, "Every master hilt is registered");
		for (var entry : Sabers.ITEMS_BY_HILT.entrySet())
		{
			try (var model = LegacyGameTests.class.getResourceAsStream("/assets/pswg/models/item/lightsaber/" + entry.getKey() + ".p3d"))
			{
				test.assertTrue(model != null && !P3dModel.read(model, true).roots().isEmpty(), "Original hilt mesh " + entry.getKey());
			}
		}
		test.setBlock(pos, Sabers.FORGE.get());
		var forge = (SaberForge) level.getBlockEntity(test.absolutePos(pos));
		var forgeMenu = (SaberForge.Menu) forge.createMenu(5, player.getInventory(), player);
		player.containerMenu = forgeMenu;
		var blade = Sabers.ITEMS_BY_HILT.get("kylo").toStack();
		forgeMenu.getSlot(0).set(blade);
		test.assertTrue(!forgeMenu.clickMenuButton(player, -1), "The forge rejects invalid settings");
		test.assertTrue(forgeMenu.clickMenuButton(player, SaberForge.EDIT_FLAG | SaberForge.UNSTABLE_FLAG | 0x0088ff), "The forge sets color and unstable style");
		var reloaded = ItemStack.parse(level.registryAccess(), blade.save(level.registryAccess())).orElseThrow();
		test.assertTrue(SaberItem.state(reloaded).unstable() && SaberItem.state(reloaded).color() == 0x0088ff, "Blade settings survive stack save");
		var fighter = serverPlayer(test);
		fighter.setItemInHand(InteractionHand.OFF_HAND, reloaded);
		SaberNetwork.handle(fighter, new SaberNetwork.Action(InteractionHand.OFF_HAND, false));
		test.assertTrue(SaberItem.state(reloaded).active(), "An offhand blade ignites through the validated action");
		SaberNetwork.handle(fighter, new SaberNetwork.Action(InteractionHand.MAIN_HAND, false));
		test.assertTrue(SaberItem.state(reloaded).active(), "A stale hand packet leaves the active saber alone");
		((SaberItem) reloaded.getItem()).use(level, fighter, InteractionHand.OFF_HAND);
		test.assertTrue(SaberItem.blocks(fighter), "The lit offhand saber can guard");
		player.containerMenu = player.inventoryMenu;
		player.setItemInHand(InteractionHand.MAIN_HAND, blade.copy());
		SaberItem.toggle(level, player, player.getMainHandItem());
		var secondary = serverPlayer(test);
		secondary.setItemInHand(InteractionHand.MAIN_HAND, player.getMainHandItem());
		SaberNetwork.handle(secondary, new SaberNetwork.Action(InteractionHand.MAIN_HAND, true));
		test.assertTrue(!secondary.getMainHandItem().isEmpty()
						&& level.getEntitiesOfClass(ThrownSaber.class, new AABB(secondary.blockPosition()).inflate(4)).isEmpty(),
				"The released secondary saber action leaves the hilt in hand");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void animatedCreaturesSaveSkinsAndRespondToDamage(GameTestHelper test)
	{
		for (var content : Creatures.ANIMATED)
		{
			var mob = test.spawn(content.type().get(), new BlockPos(2, 1, 2));
			mob.setNoAi(true);
			var data = mob.saveWithoutId(new CompoundTag());
			data.putInt("Variant", content.kind().skins - 1);
			mob.load(data);
			test.assertValueEqual(mob.variant(), content.kind().skins - 1, "A saved variant loads for " + content.kind().id);
			data.putInt("Variant", Integer.MAX_VALUE);
			mob.load(data);
			test.assertTrue(mob.variant() < content.kind().skins, "An out-of-range skin is clamped");
			if (content.kind() == AnimatedCreature.Kind.PUFFER_PIG)
			{
				mob.hurt(test.getLevel().damageSources().generic(), 1);
				test.assertValueEqual(mob.action(), AnimatedCreature.Action.PUFF, "Damage starts the synchronized puff animation");
				test.runAfterDelay(AnimatedCreature.PUFF_TICKS + 2, () -> {
					test.assertValueEqual(mob.action(), AnimatedCreature.Action.NONE, "The puff expires even with AI disabled");
					test.succeed();
				});
			}
		}
	}

	@GameTest(template = "port_test_empty")
	public static void shipRigsSeatsAndOrientationPersist(GameTestHelper test)
	{
		var level = test.getLevel();
		var xwing = P3dResources.RIGS.get(Galaxies.id("ship/xwing_t65b"));
		for (String emitter : List.of("Cannon", "Engine"))
			for (String wing : List.of("TopLeft", "TopRight", "BottomLeft", "BottomRight"))
				test.assertTrue(xwing.transform(emitter + wing) != null, "The X-wing rig has wake source " + emitter + wing);
		var pos = new BlockPos(2, 1, 2);
		for (var kind : Vehicles.Kind.values())
		{
			var rig = P3dResources.RIGS.get(Galaxies.id("ship/" + kind.id));
			test.assertTrue(rig != null && !rig.roots().isEmpty(), "Loaded the vehicle rig " + kind.id);
			var ship = Vehicles.type(kind).create(level);
			ship.setPos(Vec3.atBottomCenterOf(test.absolutePos(pos)));
			ship.setHeading(73);
			var pilot = test.makeMockPlayer(GameType.SURVIVAL);
			var rider = test.makeMockPlayer(GameType.SURVIVAL);
			test.assertTrue(pilot.startRiding(ship), "Player can mount " + kind.id);
			test.assertValueEqual(rider.startRiding(ship), kind.seats == 2, "Seat count " + kind.id);
			VehicleNetwork.handle(serverPlayer(test), new VehicleNetwork.Control(ship.getId(), VehicleNetwork.FORWARD, 45, 0));
			test.assertValueEqual(ship.throttle(), 0F, "A non-pilot cannot apply throttle");
			var saved = ship.saveWithoutId(new CompoundTag());
			var restored = Vehicles.type(kind).create(level);
			restored.load(saved);
			test.assertTrue(restored.orientation(1).equals(ship.orientation(1), 0.0001F), "Quaternion persists " + kind.id);
			pilot.stopRiding();
			rider.stopRiding();
			test.assertTrue(ship.getPassengers().isEmpty(), "Dismount clears all seats");
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void xWingSteeringUsesTheShipsLocalAxes(GameTestHelper test)
	{
		var forward = new Vector3f(0, 0, -1);
		var banked = Ship.steer(new Quaternionf(), 60, 0, true);
		test.assertTrue(banked.transform(new Vector3f(forward)).equals(forward, 0.0001F), "Rolling holds the nose on course");
		var up = banked.transform(new Vector3f(0, 1, 0));
		test.assertTrue(up.x < -0.8F, "The roll banks the ship right around the forward axis");
		var stabilized = Ship.steer(new Quaternionf(banked), 0, 0, false);
		test.assertTrue(stabilized.transform(new Vector3f(0, 1, 0)).y > up.y, "Yaw mode levels the bank without a mouse delta");
		var pitched = Ship.steer(new Quaternionf(banked), 0, 105, true).transform(new Vector3f(forward));
		test.assertTrue(pitched.dot(up) > 0.9F && pitched.z > 0, "Pitch follows the banked up axis past vertical");
		var yawed = Ship.steer(new Quaternionf(), 45, 0, false).transform(new Vector3f(forward));
		test.assertTrue(yawed.x < -0.7F && yawed.z < -0.7F, "Yaw turns the nose about the local up axis");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void xWingPilotRotationDrivesServerFlight(GameTestHelper test)
	{
		var level = test.getLevel();
		var ship = Vehicles.type(Vehicles.Kind.X_WING).create(level);
		ship.setPos(Vec3.atCenterOf(test.absolutePos(new BlockPos(2, 12, 2))));
		var pilot = serverPlayer(test);
		new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), pilot,
				CommonListenerCookie.createInitial(pilot.getGameProfile(), false));
		test.assertTrue(pilot.startRiding(ship), "The pilot boards the X-wing");
		var banked = Ship.steer(new Quaternionf(), 50, 20, true);
		VehicleNetwork.handle(serverPlayer(test), new VehicleNetwork.Rotation(ship.getId(), banked));
		VehicleNetwork.handle(pilot, new VehicleNetwork.Rotation(ship.getId() + 1, banked));
		VehicleNetwork.handle(pilot, new VehicleNetwork.Rotation(ship.getId(), new Quaternionf(Float.NaN, 0, 0, 1)));
		VehicleNetwork.handle(pilot, new VehicleNetwork.Rotation(ship.getId(), new Quaternionf(0, 0, 0, 0)));
		ship.tick();
		test.assertTrue(ship.orientation(1).equals(new Quaternionf(), 0.0001F), "Invalid rotations and unauthorized pilots are ignored");

		VehicleNetwork.handle(pilot, new VehicleNetwork.Control(ship.getId(), VehicleNetwork.FORWARD, 0, 0));
		VehicleNetwork.handle(pilot, new VehicleNetwork.Rotation(ship.getId(), new Quaternionf().rotationY(0.5F)));
		VehicleNetwork.handle(pilot, new VehicleNetwork.Rotation(ship.getId(), banked));
		ship.tick();
		test.assertTrue(ship.orientation(1).equals(banked, 0.0001F), "The latest valid orientation is used for the movement tick");
		test.assertValueEqual(ship.throttle(), 0.3F, "Throttle increases by the source increment");
		var expected = new Vec3(banked.transform(new Vector3f(0, 0, -1))).scale(0.3);
		test.assertTrue(ship.getDeltaMovement().distanceToSqr(expected) < 0.0001, "The server moves the ship down its banked, pitched heading");

		VehicleNetwork.handle(pilot, new VehicleNetwork.Rotation(ship.getId(), new Quaternionf()));
		pilot.stopRiding();
		ship.tick();
		test.assertTrue(ship.orientation(1).equals(banked, 0.0001F), "Dismount discards the queued rotation");
		test.assertValueEqual(ship.throttle(), 0F, "Unpiloted throttle below one half cuts out");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void aWingSpawnsAndUsesItsFlightRig(GameTestHelper test)
	{
		var level = test.getLevel();
		var kind = Vehicles.Kind.A_WING;
		var type = Vehicles.type(kind);
		var item = Vehicles.spawner(kind).toStack();
		test.assertValueEqual(BuiltInRegistries.ENTITY_TYPE.getKey(type), Galaxies.id("awing_rz1"), "Original A-wing entity ID");
		test.assertValueEqual(BuiltInRegistries.ITEM.getKey(item.getItem()), Galaxies.id("spawn_awing_rz1"), "Original A-wing spawn item ID");
		item.set(Vehicles.LIVERY.get(), "trainer");

		var floor = new BlockPos(2, 0, 2);
		test.setBlock(floor, Blocks.STONE);
		var clicked = test.absolutePos(floor);
		var start = Vec3.atBottomCenterOf(clicked.above());
		var pilot = serverPlayer(test);
		pilot.setYRot(0);
		pilot.setItemInHand(InteractionHand.MAIN_HAND, item);
		var context = new UseOnContext(pilot, InteractionHand.MAIN_HAND, new BlockHitResult(start, Direction.UP, clicked, false));
		test.setBlock(floor.above(), Blocks.STONE);
		test.assertValueEqual(item.useOn(context), InteractionResult.FAIL, "A block in the vanilla box prevents spawning");
		test.assertValueEqual(item.getCount(), 1, "An obstruction preserves the spawner");
		test.setBlock(floor.above(), Blocks.AIR);
		test.setBlock(floor.east(4).above(2), Blocks.STONE);
		test.assertTrue(item.useOn(context).consumesAction() && item.isEmpty(), "Spawning checks the center box and consumes the survival item");
		var ships = level.getEntities(type, new AABB(clicked.above()), ship -> true);
		test.assertValueEqual(ships.size(), 1, "The spawner creates one A-wing");
		var ship = ships.getFirst();
		test.assertValueEqual(ship.livery(), "trainer", "Spawning applies the stack livery");
		test.assertValueEqual(ship.getPickResult().get(Vehicles.LIVERY.get()), "trainer", "Picking the ship carries the livery back to its item");
		test.assertValueEqual(ship.position(), start, "The vanilla box starts at the landing surface");
		var rig = P3dResources.RIGS.get(ship.model());
		for (String source : List.of("CannonLeft", "CannonRight", "EngineLeft", "EngineRight", "EngineMiddle"))
			test.assertTrue(rig.transform(source) != null, "A-wing rig includes wake source " + source);

		new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), pilot,
				CommonListenerCookie.createInitial(pilot.getGameProfile(), false));
		test.assertTrue(ship.interact(pilot, InteractionHand.MAIN_HAND).consumesAction(), "The pilot can board the A-wing");
		test.assertValueEqual(pilot.position(), start.add(0, 2, 0), "The pilot is seated inside the cockpit");
		VehicleNetwork.handle(serverPlayer(test), new VehicleNetwork.Control(ship.getId(), VehicleNetwork.FIRE | VehicleNetwork.RIGHT, 0, 0));
		ship.tick();
		test.assertValueEqual(ship.saveWithoutId(new CompoundTag()).getInt("Cannon"), 0, "A non-pilot cannot fire the cannons");

		VehicleNetwork.handle(pilot, new VehicleNetwork.Control(ship.getId(), VehicleNetwork.FIRE | VehicleNetwork.RIGHT, 0, 0));
		ship.tick();
		assertAwingShot(test, ship, pilot, rig, "CannonLeft");
		test.runAfterDelay(1, () -> VehicleNetwork.handle(pilot, new VehicleNetwork.Control(ship.getId(), 0, 0, 0)));
		test.runAfterDelay(6, () -> {
			VehicleNetwork.handle(pilot, new VehicleNetwork.Control(ship.getId(), VehicleNetwork.FIRE, 0, 0));
			ship.tick();
			assertAwingShot(test, ship, pilot, rig, "CannonRight");

			var snapshot = ship.saveWithoutId(new CompoundTag());
			int gear = snapshot.getInt("LandingGear");
			test.assertTrue(gear > 0 && gear < 40 && snapshot.getBoolean("GearRetracted"), "The gear is retracting over forty ticks");
			var restored = type.create(level);
			restored.load(snapshot);
			test.assertValueEqual(restored.livery(), "trainer", "The livery survives an entity save and reload");
			test.assertTrue(restored.partTransform("FrontLegTop", 1).equals(ship.partTransform("FrontLegTop", 1), 0.0001F),
					"A partially retracted leg reloads at its saved angle");
			test.assertValueEqual(restored.saveWithoutId(new CompoundTag()).getInt("Cannon"), 2, "Cannon order persists");
			for (int tick = gear; tick < 40; tick++)
				restored.tick();
			test.assertValueEqual(restored.saveWithoutId(new CompoundTag()).getInt("LandingGear"), 40, "Reloaded gear finishes retracting");
		});
		test.runAfterDelay(7, () -> {
			var position = ship.position();
			VehicleNetwork.handle(pilot, new VehicleNetwork.Control(ship.getId(), VehicleNetwork.FORWARD | VehicleNetwork.ROLL, 24, 12));
			ship.tick();
			test.assertTrue(ship.throttle() > 0 && ship.getY() > position.y && Math.abs(ship.rotated(new Vec3(0, 1, 0)).x) > 0.3,
					"Pilot input applies throttle, pitch, and roll");
			ship.positionRider(pilot);
			test.assertTrue(pilot.position().distanceToSqr(ship.pilotPosition(1, 0)) < 0.0001, "The seat follows the banked ship");
			pilot.stopRiding();
			ship.discard();
			test.succeed();
		});
	}

	private static void assertAwingShot(GameTestHelper test, Ship ship, ServerPlayer pilot, P3dModel rig, String socket)
	{
		var anchor = rig.transform(socket);
		var center = ship.position().add(0, ship.modelHeight(), 0);
		var muzzle = center.add(ship.rotated(new Vec3(anchor.m30(), anchor.m31(), anchor.m32())));
		var bolts = test.getLevel().getEntitiesOfClass(BlasterBolt.class, AABB.ofSize(muzzle, 0.1, 0.1, 0.1), bolt -> bolt.getOwner() == pilot);
		test.assertValueEqual(bolts.size(), 1, "A bolt originates at " + socket);
		var bolt = bolts.getFirst();
		var convergence = center.add(ship.rotated(new Vec3(0, 0, -40)));
		var expected = convergence.subtract(muzzle).normalize().scale(5);
		test.assertTrue(expected.distanceToSqr(bolt.getDeltaMovement()) < 0.0001, "The bolt converges at forty blocks at full speed");
		var state = bolt.saveWithoutId(new CompoundTag());
		test.assertTrue(state.getBoolean("IgnoresWater") && state.getFloat("Damage") == 50 && state.getDouble("Range") == 100,
				"The cannon retains the original water behavior, damage, and range");
		bolt.discard();
	}

	@GameTest(template = "port_test_empty")
	public static void jetpackSlotPersistsAndRejectsInvalidFlight(GameTestHelper test)
	{
		var player = serverPlayer(test);
		var curios = CuriosApi.getCuriosInventory(player).orElseThrow();
		var back = new SlotContext("back", player, 0, false, true);
		var armor = new ItemStack(Items.IRON_CHESTPLATE);
		player.setItemSlot(EquipmentSlot.CHEST, armor);
		test.assertTrue(curios.getStacksHandler("back").isPresent() && !CuriosApi.isStackValid(back, armor),
				"Curios provides a Back slot that rejects chest armor");
		JetpackNetwork.handle(player, new JetpackNetwork.Input(JetpackNetwork.ASCEND));
		NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
		test.assertTrue(!Jetpacks.authorizedFlight(player), "A client cannot request thrust without a pack");
		for (var item : Jetpacks.PACKS)
			test.assertTrue(CuriosApi.isStackValid(back, item.toStack()), "Jetpacks belong in the Curios Back slot");
		var pack = Jetpacks.PACKS.getFirst().toStack();
		curios.setEquippedCurio("back", 0, pack);
		var saved = player.saveWithoutId(new CompoundTag());
		var copy = serverPlayer(test);
		copy.load(saved);
		var restored = CuriosApi.getCuriosInventory(copy).orElseThrow().findCurio("back", 0).orElseThrow();
		test.assertTrue(ItemStack.matches(restored.stack(), pack) && copy.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),
				"The Curios jetpack and chest armor coexist after reload");
		player.fallDistance = 6;
		JetpackNetwork.handle(player, new JetpackNetwork.Input(JetpackNetwork.ASCEND));
		NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
		test.assertTrue(Jetpacks.authorizedFlight(player) && player.getDeltaMovement().y > 0 && player.fallDistance == 0,
				"Fresh input generates thrust and arrests fall damage");
		JetpackNetwork.handle(player, new JetpackNetwork.Input(JetpackNetwork.DESCEND));
		NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
		test.assertTrue(!Jetpacks.authorizedFlight(player), "Descending releases thrust");
		JetpackNetwork.handle(player, new JetpackNetwork.Input(JetpackNetwork.ASCEND));
		curios.setEquippedCurio("back", 0, ItemStack.EMPTY);
		NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
		test.assertTrue(!Jetpacks.hasJetpack(player) && !Jetpacks.authorizedFlight(player)
				&& ItemStack.matches(armor, player.getItemBySlot(EquipmentSlot.CHEST)), "Removing the pack cancels thrust and leaves chest armor equipped");
		for (var variant : Jetpacks.PACKS)
			test.assertTrue(CuriosApi.isStackValid(back, variant.toStack()), "Every jetpack fits the Curios Back slot");
		test.assertValueEqual(Jetpacks.ACCESSORIES.size(), 12, "Released back items and the Clone backpack are registered");
		for (var item : Jetpacks.ACCESSORIES)
		{
			test.assertTrue(CuriosApi.isStackValid(back, item.toStack()), "Decorative equipment belongs in the Curios Back slot");
			curios.setEquippedCurio("back", 0, item.toStack());
			copy.load(player.saveWithoutId(new CompoundTag()));
			var accessory = CuriosApi.getCuriosInventory(copy).orElseThrow().findCurio("back", 0).orElseThrow();
			test.assertTrue(accessory.stack().is(item.get()) && copy.getItemBySlot(EquipmentSlot.CHEST).is(Items.IRON_CHESTPLATE),
					"Back equipment survives reload alongside chest armor");
			JetpackNetwork.handle(player, new JetpackNetwork.Input(JetpackNetwork.ASCEND));
			NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
			test.assertTrue(!Jetpacks.authorizedFlight(player), "Decorative equipment cannot grant thrust");
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void releasedCratesAndClusterLightCraft(GameTestHelper test)
	{
		var level = test.getLevel();
		var crate = new BlockPos(2, 1, 2);
		for (String name : List.of("segmented_crate", "gray_segmented_crate", "gray_panel_crate"))
		{
			var block = BuiltInRegistries.BLOCK.get(Galaxies.id(name));
			test.setBlock(crate, block);
			var storage = (Container) level.getBlockEntity(test.absolutePos(crate));
			test.assertTrue(storage != null && storage.getContainerSize() == 15, "The released ID opens 15 slots: " + name);
			test.assertValueEqual(BuiltInRegistries.ITEM.getKey(block.asItem()), Galaxies.id(name), "The crate has its released item ID");
			var state = level.getBlockState(test.absolutePos(crate));
			var east = state.setValue(BlockStateProperties.FACING, Direction.EAST).getShape(level, test.absolutePos(crate)).bounds();
			var north = state.setValue(BlockStateProperties.FACING, Direction.NORTH).getShape(level, test.absolutePos(crate)).bounds();
			test.assertTrue(east.getZsize() == 1.75 && north.getXsize() == 1.75, "The released long bounds rotate with placement");
		}
		var metal = GalaxiesItems.PLASTEEL_INGOT.toStack();
		var panel = GalaxiesItems.LIGHT_PANEL.toStack();
		var input = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, metal, ItemStack.EMPTY,
				metal, panel, metal, ItemStack.EMPTY, metal, ItemStack.EMPTY));
		var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
		test.assertValueEqual(recipe.id(), Galaxies.id("tarkin/wall_cluster_light"), "The original recipe ID is loaded");
		var result = recipe.value().assemble(input, level.registryAccess());
		test.assertTrue(result.is(GalaxiesBlocks.WALL_CLUSTER_LIGHT.get().asItem()) && result.getCount() == 4, "Original crafting output");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void releasedCreatureMovementAndPaint(GameTestHelper test)
	{
		for (int x = 0; x < 8; x++)
			for (int z = 0; z < 8; z++)
				test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
		var worrt = test.spawn(Creatures.WORRT.get(), new BlockPos(2, 1, 2));
		var skitter = test.spawn(Creatures.SAND_SKITTER.get(), new BlockPos(2, 1, 3));
		var droid = test.spawn(Creatures.DROIDS.getFirst().type().get(), new BlockPos(2, 1, 6));
		var tag = droid.saveWithoutId(new CompoundTag());
		var paint = new Astromech.Paint("r", false, "r2d2", 0xff00ff, 0xffff00, 0x00ffff);
		var parameters = new CompoundTag();
		parameters.putString("series", paint.series());
		parameters.putBoolean("usingPaintPreset", paint.usingPaintPreset());
		parameters.putString("paintPreset", paint.paintPreset());
		parameters.putInt("baseTint", paint.baseTint());
		parameters.putInt("domeTint", paint.domeTint());
		parameters.putInt("paintTint", paint.paintTint());
		tag.put("pswg:astromech_parameters", parameters);
		droid.load(tag);
		var copy = Creatures.DROIDS.getFirst().type().get().create(test.getLevel());
		copy.load(droid.saveWithoutId(new CompoundTag()));
		test.assertValueEqual(copy.paint(), paint, "The released custom paint NBT survives reload");
		test.assertValueEqual(worrt.getAttributeValue(Attributes.MOVEMENT_SPEED), 1D, "Released Worrt movement attribute");
		var hopTarget = test.absolutePos(new BlockPos(1, 1, 2));
		worrt.getMoveControl().setWantedPosition(hopTarget.getX() + 0.5, hopTarget.getY(), hopTarget.getZ() + 0.5, 0.7);
		worrt.jumpFromGround();
		test.assertTrue(worrt.getDeltaMovement().y > 0.3, "Worrt uses the released speed-dependent hop");
		var start = droid.position();
		var target = test.absolutePos(new BlockPos(6, 1, 6));
		// Keep the random stroll goal from replacing this test's scripted route.
		droid.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
		droid.setOnGround(true);
		test.assertTrue(droid.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 0.2),
				"The droid finds a route");
		test.runAfterDelay(12, () -> {
			test.assertTrue(droid.extension(1) > 0 && droid.extension(1) < 1, "The center leg is extending");
			test.assertTrue(droid.position().distanceToSqr(start) < 0.01, "Leg extension precedes driving");
			test.assertTrue(skitter.isAlive() && worrt.getTarget() == null, "The Worrt leaves nearby skitters alone");
		});
		test.runAfterDelay(40, () -> {
			test.assertTrue(droid.position().distanceToSqr(start) > 0.05, "The droid travels once its leg is extended");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void nerveCloudAccumulatesDoseAndPersists(GameTestHelper test)
	{
		var level = test.getLevel();
		var center = new BlockPos(2, 2, 2);
		for (var face : Direction.values()) test.setBlock(center.relative(face), Blocks.OBSIDIAN);
		var target = test.spawn(EntityType.PIG, center);
		target.setNoAi(true);
		var grenade = GadgetCharge.create(Demolitions.Variant.NERVE, level, Vec3.atBottomCenterOf(test.absolutePos(center.below())), null);
		grenade.arm(0);
		level.addFreshEntity(grenade);
		test.runAfterDelay(12, () -> {
			var gas = level.getEntitiesOfClass(SmokeCloud.class, new AABB(test.absolutePos(center)).inflate(3)).getFirst();
			test.assertTrue(target.hasEffect(Demolitions.INTOXICATED), "Nerve gas applies the registered intoxication effect after exposure");
			var tag = gas.saveWithoutId(new CompoundTag());
			test.assertTrue(!tag.getList("Cells", CompoundTag.TAG_COMPOUND).isEmpty() && !tag.getList("Exposure", CompoundTag.TAG_COMPOUND).isEmpty(),
					"Cloud cells and accumulated dose serialize");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void infernoCharsExposedBlocksAndTripwireUsesMountedFace(GameTestHelper test)
	{
		var level = test.getLevel();
		var center = new BlockPos(3, 2, 3);
		var charred = center.north();
		test.setBlock(charred, Blocks.OAK_LOG);
		var grenade = GadgetCharge.create(Demolitions.Variant.INFERNO, level, Vec3.atBottomCenterOf(test.absolutePos(center)), null);
		grenade.arm(0);
		level.addFreshEntity(grenade);
		var wall = new BlockPos(0, 2, 1);
		test.setBlock(wall, Blocks.OBSIDIAN);
		var from = Vec3.atCenterOf(test.absolutePos(wall)).add(0.95, 0, 0);
		var tripwire = GadgetCharge.create(Demolitions.Variant.TRIPWIRE, level, from, null);
		tripwire.setDeltaMovement(new Vec3(-0.6, 0, 0));
		level.addFreshEntity(tripwire);
		test.runAfterDelay(12, () -> {
			test.assertBlockPresent(Demolitions.CHARRED.get(), charred);
			test.assertValueEqual(tripwire.mountedFace(), Direction.EAST, "Tripwire attaches to the impact face");
			test.setBlock(wall.east(2), Blocks.OBSIDIAN);
			tripwire.arm(0);
		});
		test.runAfterDelay(15, () -> {
			test.assertTrue(Math.abs(tripwire.beamLength() - 0.99F) < 0.02F,
					"The beam stops at the obstructing block while the tripwire stays armed");
			test.setBlock(wall.east(2), Blocks.AIR);
			var crossing = test.spawn(EntityType.ARMOR_STAND, wall.east(2));
			crossing.setPos(Vec3.atBottomCenterOf(test.absolutePos(wall.east(2))));
		});
		test.runAfterDelay(18, () -> {
			test.assertTrue(tripwire.isDetonating() || !tripwire.isAlive(), "A player-sized entity crossing the beam triggers the mine");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void speciesMannequinAndCreatureStatePersists(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = serverPlayer(test);
		test.assertValueEqual(Species.PROFILES.size(), 22, "The legacy species and six archived species are loaded");
		test.assertValueEqual(Species.appearance(player), Species.DEFAULT, "New players keep their Minecraft skin");
		var look = new Species.Appearance("togruta", true, Map.of("body", "teal", "face", "5", "humanoid_eye_color", "80123456"));
		SpeciesNetwork.select(player, player.getId(), look);
		SpeciesNetwork.select(player, player.getId(), new Species.Appearance("togruta", true, Map.of("body", "invalid")));
		var loaded = serverPlayer(test);
		loaded.load(player.saveWithoutId(new CompoundTag()));
		test.assertValueEqual(Species.appearance(loaded), look, "A validated appearance survives reload and invalid choices are ignored");
		var stand = test.spawn(SpeciesItems.TYPE.get(), new BlockPos(2, 1, 2));
		SpeciesNetwork.select(player, stand.getId(), look);
		test.assertValueEqual(stand.appearance(), Species.DEFAULT, "Only a held wizard can edit the mannequin");
		player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SpeciesItems.WIZARD.get()));
		SpeciesNetwork.select(player, stand.getId(), look);
		var reloaded = SpeciesItems.TYPE.get().create(level);
		reloaded.load(stand.saveWithoutId(new CompoundTag()));
		test.assertValueEqual(reloaded.appearance(), look, "Mannequin appearance persists separately from its owner");
		var humanoid = test.spawn(SpeciesItems.HUMANOID.get(), new BlockPos(2, 1, 3));
		var humanoidAppearance = (SpeciesActor)humanoid;
		test.assertValueEqual(humanoidAppearance.appearance(), Species.create("human", false), "Humanoids start as human");
		if (SpeciesItems.usesSwbbHumanoid())
			SwbbHumanoidChecks.verify(test, humanoid, player);
		var insurgent = Map.of("body", "orange", "eyes", "blue", "humanoid_clothes_underlayer", "mimbanese_insurgent",
				"humanoid_clothes_boots", "mimbanese_insurgent", "humanoid_clothes_gloves", "mimbanese_insurgent");
		var arcona = Map.of("body", "pine", "eyes", "pink", "eye_shape", "10",
				"humanoid_clothes_accessories", "goggles_green");
		var gotal = Map.of("fur", "chocolate", "skin", "tan", "horns", "2", "beard", "3", "humanoid_eye_color", "ff00ff");
		var iktotchi = Map.of("body", "red", "horn_color", "4", "humanoid_clothes_outerwear", "jedi1");
		var kyuzo = Map.of("body", "green", "eyes", "lime", "mouth_cover", "8",
				"humanoid_clothes_underlayer", "jumpsuit");
		var monCalamari = Map.of("body", "d9e7f7", "pattern", "7", "chin_markings", "3", "eyes", "red",
				"eye_shape", "open", "humanoid_clothes_outerwear", "shroud_brown");
		var trandoshan = Map.of("body", "indigo", "eyes", "purple", "eye_clouding", "left", "mouth", "smile",
				"head_shape", "2", "horns", "16", "humanoid_clothes_underlayer", "trandoshan_yellow_jumpsuit",
				"humanoid_clothes_outerwear", "trandoshan_ballistic_vest", "humanoid_clothes_belt", "trandoshan_belt",
				"humanoid_clothes_boots", "trandoshan_ankle_band");
		for (String species : Species.PROFILES.keySet())
		{
			for (boolean female : new boolean[] { false, true })
			{
				var appearance = switch (species)
				{
					case "arcona" -> new Species.Appearance(species, female, arcona);
					case "gotal" -> new Species.Appearance(species, female, gotal);
					case "iktotchi" -> new Species.Appearance(species, female, iktotchi);
					case "kyuzo" -> new Species.Appearance(species, female, kyuzo);
					case "mimbanese" -> new Species.Appearance(species, female, insurgent);
					case "mon_calamari" -> new Species.Appearance(species, female, monCalamari);
					case "trandoshan" -> new Species.Appearance(species, female, trandoshan);
					default -> Species.create(species, female);
				};
				SpeciesNetwork.select(player, humanoid.getId(), appearance);
				test.assertValueEqual(humanoidAppearance.appearance(), appearance, "The wizard can select " + species);
				var copy = SpeciesItems.HUMANOID.get().create(level);
				copy.load(humanoid.saveWithoutId(new CompoundTag()));
				test.assertValueEqual(((SpeciesActor)copy).appearance(), appearance, "The humanoid saves " + species);
			}
		}
		SpeciesNetwork.select(player, humanoid.getId(), Species.DEFAULT);
		test.assertValueEqual(humanoidAppearance.appearance(), Species.create("human", false), "Clearing a humanoid restores its default");
		for (var type : Creatures.DROIDS)
		{
			var droid = type.type().get().create(level);
			droid.cargo().setItem(3, new ItemStack(Items.IRON_NUGGET, 4));
			var copy = type.type().get().create(level);
			copy.load(droid.saveWithoutId(new CompoundTag()));
			test.assertTrue(copy.paint().equals(droid.paint()) && copy.cargo().getItem(3).getCount() == 4, "Droid livery and cargo reload");
		}
		var bantha = Creatures.BANTHA.get().create(level);
		test.assertTrue(bantha.getBreedOffspring(level, bantha).playerBred(), "Bred banthas accept riders");
		test.assertTrue(Creatures.FAA.get().create(level).getBucketItemStack().is(Creatures.FAA_BUCKET.get()), "Faa uses its own bucket");
		test.assertTrue(Creatures.LAA.get().create(level).getBucketItemStack().is(Creatures.LAA_BUCKET.get()), "Laa uses its own bucket");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void vaporatorRestoresInputAndProgress(GameTestHelper test)
	{
		var level = test.getLevel();
		var pos = new BlockPos(2, 1, 2);
		test.setBlock(pos, LegacyUtilities.VAPORATOR.get());
		var machine = (MoistureVaporator.Inventory) level.getBlockEntity(test.absolutePos(pos));
		var book = level.getRecipeManager().getAllRecipesFor(LegacyUtilities.VAPORATING.get());
		test.assertValueEqual(book.size(), 2, "Both legacy vaporator recipes are discoverable");
		var farm = pos.east().below();
		test.setBlock(farm, Blocks.FARMLAND);
		var farmland = level.getBlockState(test.absolutePos(farm));
		farmland.randomTick(level, test.absolutePos(farm), level.random);
		test.assertValueEqual(level.getBlockState(test.absolutePos(farm)).getValue(net.minecraft.world.level.block.FarmBlock.MOISTURE), 7,
				"The vaporator irrigates nearby farmland");
		test.assertTrue(!machine.canPlaceItem(0, new ItemStack(Items.STICK)), "Unrelated items cannot enter input");
		machine.setItem(0, new ItemStack(Items.GLASS_BOTTLE));
		var before = level.getBlockState(test.absolutePos(pos));
		for (int tick = 0; tick < 245; tick++) MoistureVaporator.Inventory.tick(level, test.absolutePos(pos), before, machine);
		var snapshot = machine.saveWithoutMetadata(level.registryAccess());
		machine.loadWithComponents(snapshot, level.registryAccess());
		test.assertValueEqual(machine.progress(), 245, "Partly filled container progress persists");
		for (int tick = 245; tick < 400; tick++) MoistureVaporator.Inventory.tick(level, test.absolutePos(pos), before, machine);
		test.assertTrue(machine.getItem(0).isEmpty() && machine.getItem(1).get(DataComponents.POTION_CONTENTS).is(Potions.WATER),
				"A full original collection cycle makes one water bottle");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void cableTransfersPowerAndDoorAppliesInsertAndRedstone(GameTestHelper test)
	{
		var level = test.getLevel();
		var source = new BlockPos(1, 1, 1);
		var target = new BlockPos(4, 1, 1);
		var state = LegacyUtilities.COUPLING.get().defaultBlockState().setValue(PowerCoupling.FACING, Direction.UP);
		for (var pos : new BlockPos[] { source, target })
		{
			test.setBlock(pos.below(), Blocks.STONE);
			test.setBlock(pos, state);
		}
		var from = (PowerCoupling.Links) level.getBlockEntity(test.absolutePos(source));
		var to = (PowerCoupling.Links) level.getBlockEntity(test.absolutePos(target));
		test.assertTrue(from.connect(to) && !to.connect(from), "Links are directed and prevent an immediate reverse duplicate");
		from.loadWithComponents(from.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
		to.loadWithComponents(to.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
		test.assertTrue(from.outgoing().contains(test.absolutePos(target)), "A cable target survives block-entity reload");
		test.setBlock(source.north(), Blocks.REDSTONE_BLOCK);
		var door = new BlockPos(2, 1, 3);
		test.setBlock(door.below(), Blocks.STONE);
		test.setBlock(door, LegacyUtilities.SLIDING_DOOR.get());
		LegacyUtilities.SLIDING_DOOR.get().setPlacedBy(level, test.absolutePos(door), level.getBlockState(test.absolutePos(door)), null, ItemStack.EMPTY);
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var insert = BuiltInRegistries.ITEM.get(Galaxies.id("red_door_insert"));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(insert));
		test.useBlock(door.above(), player);
		var upper = level.getBlockState(test.absolutePos(door.above()));
		test.assertTrue(upper.getValue(SlidingDoor.HALF) == DoubleBlockHalf.UPPER && SlidingDoor.color(upper) == DyeColor.RED && !upper.getValue(SlidingDoor.OPEN),
				"An insert placed in the upper half updates and closes both halves");
		test.assertTrue(player.getMainHandItem().isEmpty(), "Survival consumes one door panel");
		test.setBlock(door.west(), Blocks.REDSTONE_BLOCK);
		test.assertTrue(level.getBlockState(test.absolutePos(door.above())).getValue(SlidingDoor.OPEN), "Redstone opens both door halves");
		test.runAfterDelay(8, () -> {
			test.assertValueEqual(level.getBlockState(test.absolutePos(target)).getValue(PowerCoupling.POWER), 15, "Redstone reaches a reloaded coupling");
			test.setBlock(source.north(), Blocks.AIR);
		});
		test.runAfterDelay(15, () -> {
			test.assertValueEqual(level.getBlockState(test.absolutePos(target)).getValue(PowerCoupling.POWER), 0, "A powered link clears when its input is removed");
			test.setBlock(door.west(), Blocks.AIR);
			test.assertTrue(!level.getBlockState(test.absolutePos(door)).getValue(SlidingDoor.OPEN), "Removing the signal closes the door");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void occupiedTerrariumCarriesWaterAndReleasesFish(GameTestHelper test)
	{
		var level = test.getLevel();
		var pos = new BlockPos(2, 1, 2);
		var place = pos.east(2);
		var absolute = test.absolutePos(pos);
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		test.setBlock(pos, LegacyUtilities.TERRARIUM.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Creatures.FAA_BUCKET.get()));
		test.useBlock(pos, player);
		var cage = (CreatureCage.Contents) level.getBlockEntity(absolute);
		test.assertTrue(cage.occupied() && player.getMainHandItem().is(Items.BUCKET), "A fish bucket fills the terrarium, stores the fish, and returns the bucket");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(true);
		test.useBlock(pos, player);
		test.assertBlockNotPresent(LegacyUtilities.TERRARIUM.get(), pos);
		var packed = player.getInventory().getItem(0);
		test.assertTrue(packed.has(DataComponents.BLOCK_ENTITY_DATA) && packed.has(DataComponents.BLOCK_STATE), "The carried item stores water and fish");
		var target = test.absolutePos(place);
		test.setBlock(place.below(), Blocks.STONE);
		player.setShiftKeyDown(false);
		player.setPos(Vec3.atBottomCenterOf(target.north()));
		var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(target.below()), Direction.UP, target.below(), false);
		packed.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		var replacement = (CreatureCage.Contents) level.getBlockEntity(target);
		test.assertTrue(replacement != null && replacement.occupied() && level.getBlockState(target).getValue(CreatureCage.Terrarium.WATER) == 9, "Placing the item restores the contents and water");
		test.useBlock(place, player);
		test.assertTrue(!replacement.occupied(), "Releasing the fish clears the cage");
		test.assertEntityPresent(Creatures.FAA.get(), place.above());
		test.succeed();
	}
}
