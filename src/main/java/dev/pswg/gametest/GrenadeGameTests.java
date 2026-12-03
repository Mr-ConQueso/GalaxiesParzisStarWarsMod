package dev.pswg.gametest;

import dev.pswg.Galaxies;
import dev.pswg.GalaxiesConfig;
import dev.pswg.container.DecorativeContent;
import dev.pswg.gadgets.Demolitions;
import dev.pswg.gadgets.Demolitions.Variant;
import dev.pswg.gadgets.GadgetCharge;
import dev.pswg.gadgets.SmokeCloud;
import dev.pswg.model.g3d.G3dResources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@GameTestHolder(Galaxies.MODID)
@PrefixGameTestTemplate(false)
public final class GrenadeGameTests
{
	private static final Map<Variant, Integer> CAPACITIES = Map.of(Variant.THERMAL, 5, Variant.FRAGMENTATION, 3,
			Variant.SMOKE, 5, Variant.IMPACT, 4, Variant.INFERNO, 3, Variant.NERVE, 3, Variant.CRYOBAN, 5);

	@GameTest(template = "port_test_empty")
	public static void explosivesUseServerSettings(GameTestHelper test)
	{
		var level = test.getLevel();
		var glass = new BlockPos(2, 1, 2);
		var origin = Vec3.atCenterOf(test.absolutePos(glass.above()));
		boolean destruction = GalaxiesConfig.ALLOW_DESTRUCTION.isTrue();
		int fuse = GalaxiesConfig.SONIC_FUSE_TICKS.getAsInt();
		double blastPower = GalaxiesConfig.SONIC_BLAST_POWER.getAsDouble();
		int fogTicks = GalaxiesConfig.BACTA_FOG_TICKS.getAsInt();
		try
		{
			GalaxiesConfig.ALLOW_DESTRUCTION.set(false);
			test.setBlock(glass, Blocks.GLASS);
			var thermal = GadgetCharge.create(Variant.THERMAL, level, origin, null);
			thermal.arm(0);
			thermal.tick();
			test.assertTrue(!thermal.isAlive(), "The charge still detonates with block destruction disabled");
			test.assertBlockPresent(Blocks.GLASS, glass);

			GalaxiesConfig.SONIC_FUSE_TICKS.set(24);
			GalaxiesConfig.SONIC_BLAST_POWER.set(3.5);
			var sonic = Demolitions.SONIC.get().asProjectile(level, origin, Demolitions.SONIC.toStack(), Direction.UP);
			var saved = sonic.saveWithoutId(new CompoundTag());
			test.assertValueEqual(saved.getInt("Fuse"), 24, "The dispenser uses the configured fuse");
			test.assertValueEqual(saved.getFloat("Power"), 3.5F, "The new charge uses the configured blast power");

			GalaxiesConfig.BACTA_FOG_TICKS.set(31);
			test.assertValueEqual(Demolitions.BACTA_CLOUD.get().create(level).maxAge(), 31, "Bacta fog uses the configured lifetime");
		}
		finally
		{
			GalaxiesConfig.ALLOW_DESTRUCTION.set(destruction);
			GalaxiesConfig.SONIC_FUSE_TICKS.set(fuse);
			GalaxiesConfig.SONIC_BLAST_POWER.set(blastPower);
			GalaxiesConfig.BACTA_FOG_TICKS.set(fogTicks);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty", timeoutTicks = 230)
	public static void bactaBombHealsAlongTheGround(GameTestHelper test)
	{
		var level = test.getLevel();
		for (int x = 0; x < 5; x++)
			for (int z = 0; z < 5; z++)
				test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
		for (int z = 0; z < 5; z++)
			for (int y = 2; y <= 4; y++)
				test.setBlock(new BlockPos(3, y, z), Blocks.STONE);
		var slab = new BlockPos(1, 2, 2);
		test.setBlock(slab, Blocks.STONE_SLAB);
		var onSlab = test.spawn(EntityType.PIG, slab);
		onSlab.setPos(Vec3.atBottomCenterOf(test.absolutePos(slab)).add(0, 0.5, 0));
		var behindWall = test.spawn(EntityType.PIG, new BlockPos(4, 2, 2));
		var aboveFog = test.spawn(EntityType.PIG, new BlockPos(2, 4, 3));
		aboveFog.setNoGravity(true);
		for (var pig : List.of(onSlab, behindWall, aboveFog))
		{
			pig.setNoAi(true);
			pig.setHealth(4);
		}

		var origin = test.absolutePos(new BlockPos(2, 2, 2));
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(origin));
		var stack = Demolitions.BACTA.toStack(2);
		player.setItemInHand(InteractionHand.OFF_HAND, stack);
		Demolitions.BACTA.get().use(level, player, InteractionHand.OFF_HAND);
		test.assertValueEqual(stack.getCount(), 1, "Throwing the Bacta Bomb consumes one item");
		var bounds = new AABB(origin).inflate(4);
		var thrown = level.getEntitiesOfClass(GadgetCharge.class, bounds, charge -> charge.variant() == Variant.BACTA).getFirst();
		test.assertTrue(thrown.isPrimed() && thrown.getOwner() == player, "The bomb starts its fuse on throw");
		thrown.setPos(Vec3.atBottomCenterOf(origin).add(0, 3, 0));
		thrown.arm(0);

		test.runAfterDelay(5, () -> {
			var cloud = level.getEntitiesOfClass(SmokeCloud.class, bounds, SmokeCloud::isBacta).getFirst();
			test.assertTrue(!thrown.isAlive() && Math.abs(cloud.getY() - origin.getY()) < 0.01, "An airborne bomb releases fog on the floor");
			test.assertValueEqual(cloud.visualCells().get(test.absolutePos(slab)).floorOffset(), 0.5F, "The fog follows the slab surface");
			test.assertValueEqual(onSlab.getHealth(), 6F, "Fog restores one heart to a mob standing in it");
			test.assertValueEqual(behindWall.getHealth(), 4F, "A tall wall blocks the fog");
			test.assertValueEqual(aboveFog.getHealth(), 4F, "Fog stays below the airborne mob");
			test.assertBlockPresent(Blocks.STONE_SLAB, slab);

			var saved = cloud.saveWithoutId(new CompoundTag());
			cloud.discard();
			var restored = Demolitions.BACTA_CLOUD.get().create(level);
			restored.load(saved);
			test.assertValueEqual(restored.cloudAge(), cloud.cloudAge(), "The fog retains its age in a save");
			test.assertTrue(level.addFreshEntity(restored), "The saved cloud reloads");
			test.runAfterDelay(22, () -> test.assertValueEqual(onSlab.getHealth(), 8F, "The restored fog continues to heal"));
			test.runAfterDelay(202, () -> {
				test.assertTrue(!restored.isAlive(), "The fog expires at the end of its original lifetime");
				test.succeed();
			});
		});
	}

	@GameTest(template = "port_test_empty")
	public static void electrobinocularsStartAndReleaseFromEitherHand(GameTestHelper test)
	{
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var binoculars = DecorativeContent.ELECTROBINOCULARS.get();
		for (var hand : InteractionHand.values())
		{
			player.setItemInHand(hand, binoculars.getDefaultInstance());
			binoculars.use(test.getLevel(), player, hand);
			test.assertTrue(player.isUsingItem() && player.getUsedItemHand() == hand, "Binoculars start use from " + hand);
			test.assertValueEqual(player.getUseItem().getUseAnimation(), UseAnim.SPYGLASS, "Binoculars use the spyglass animation");
			player.releaseUsingItem();
			test.assertTrue(!player.isUsingItem(), "Releasing use lowers the binoculars");
			player.setItemInHand(hand, ItemStack.EMPTY);
		}
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void sonicImploderFusesAndBlastsWithoutBreakingBlocks(GameTestHelper test)
	{
		var level = test.getLevel();
		var origin = test.absolutePos(new BlockPos(2, 1, 2));
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(origin));
		var stack = Demolitions.SONIC.toStack(2);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		Demolitions.SONIC.get().use(level, player, InteractionHand.MAIN_HAND);
		test.assertValueEqual(stack.getCount(), 1, "A throw consumes one Imploder");
		var thrown = level.getEntitiesOfClass(GadgetCharge.class, new AABB(origin).inflate(3),
				charge -> charge.variant() == Variant.SONIC).getFirst();
		test.assertTrue(thrown.isPrimed() && thrown.getOwner() == player, "The thrown Imploder automatically starts its fuse");
		var saved = thrown.saveWithoutId(new CompoundTag());
		thrown.discard();
		var charge = GadgetCharge.create(Variant.SONIC, level, Vec3.atBottomCenterOf(origin), null);
		charge.load(saved);
		test.assertTrue(charge.isPrimed(), "The fuse persists");
		charge.setPos(Vec3.atBottomCenterOf(origin));
		charge.setDeltaMovement(Vec3.ZERO);
		charge.arm(2);
		level.addFreshEntity(charge);
		var fragile = new BlockPos(2, 0, 2);
		test.setBlock(fragile, Blocks.GLASS);
		var nearby = test.spawn(EntityType.PIG, new BlockPos(3, 1, 2));
		test.runAfterDelay(5, () -> {
			test.assertTrue(!charge.isAlive(), "The Imploder detonates after its fuse");
			test.assertTrue(nearby.getHealth() < nearby.getMaxHealth(), "The blast damages an exposed nearby mob");
			test.assertBlockPresent(Blocks.GLASS, fragile);
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty", timeoutTicks = 340)
	public static void idleGrenadesConvertAfterReload(GameTestHelper test)
	{
		var level = test.getLevel();
		var positions = new LinkedHashMap<Variant, BlockPos>();
		int index = 0;
		for (var variant : CAPACITIES.keySet())
		{
			var pos = new BlockPos(1 + index % 3, 1, 1 + index / 3);
			index++;
			positions.put(variant, pos);
			test.setBlock(pos.below(), Blocks.STONE);
			level.addFreshEntity(GadgetCharge.create(variant, level, Vec3.atBottomCenterOf(test.absolutePos(pos)).add(0, 0.1, 0), null));
		}
		var slab = new BlockPos(4, 1, 1);
		test.setBlock(slab, Blocks.STONE_SLAB);
		level.addFreshEntity(GadgetCharge.create(Variant.NERVE, level, Vec3.atBottomCenterOf(test.absolutePos(slab)).add(0, 0.6, 0), null));
		var armedPos = new BlockPos(4, 1, 3);
		test.setBlock(armedPos.below(), Blocks.STONE);
		var armed = GadgetCharge.create(Variant.INFERNO, level, Vec3.atBottomCenterOf(test.absolutePos(armedPos)).add(0, 0.1, 0), null);
		armed.arm(500);
		level.addFreshEntity(armed);

		var smokePos = test.absolutePos(positions.get(Variant.SMOKE));
		test.runAfterDelay(150, () -> {
			var charges = level.getEntitiesOfClass(GadgetCharge.class, new AABB(smokePos),
					charge -> charge.variant() == Variant.SMOKE);
			test.assertValueEqual(charges.size(), 1, "An idle smoke grenade still exists before the timeout");
			var smoke = charges.getFirst();
			var saved = smoke.saveWithoutId(new CompoundTag());
			smoke.discard();
			var restored = GadgetCharge.create(Variant.SMOKE, level, smoke.position(), null);
			restored.load(saved);
			test.assertTrue(level.addFreshEntity(restored), "The idle smoke grenade reloads");
		});
		test.runAfterDelay(295, () -> positions.values().forEach(pos -> test.assertBlockPresent(Blocks.AIR, pos)));
		test.runAfterDelay(315, () -> {
			positions.forEach((variant, pos) -> {
				var cluster = variant.cluster();
				test.assertBlockPresent(cluster, pos);
				test.assertValueEqual(test.getBlockState(pos).getValue(cluster.sizeProperty()), 1, variant + " settles into a single grenade");
			});
			test.assertBlockPresent(Blocks.STONE_SLAB, slab);
			test.assertBlockPresent(Variant.NERVE.cluster(), slab.above());
			test.assertBlockPresent(Blocks.AIR, armedPos);
			test.assertTrue(armed.isAlive() && armed.isPrimed(), "A primed charge keeps its fuse after the idle timeout");
			armed.discard();
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void clustersAcceptRecoverAndReleaseGrenades(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var positions = new LinkedHashMap<Variant, BlockPos>();
		int index = 0;
		for (var entry : CAPACITIES.entrySet())
		{
			var variant = entry.getKey();
			int capacity = entry.getValue();
			var pos = new BlockPos(1 + index % 3, 1, 1 + index / 3);
			index++;
			positions.put(variant, pos);
			test.setBlock(pos.below(), Blocks.STONE);
			var cluster = variant.cluster();
			test.setBlock(pos, cluster);
			var size = cluster.sizeProperty();
			var stack = new ItemStack(variant.item(), capacity);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			for (int i = 1; i < capacity; i++)
				test.useBlock(pos, player);
			test.useBlock(pos, player);
			test.assertValueEqual(test.getBlockState(pos).getValue(size), capacity, variant + " caps the cluster at its authored capacity");
			test.assertValueEqual(stack.getCount(), 1, "Only grenades added to the cluster are consumed");
			test.assertTrue(cluster.asItem() == Items.AIR, "The cluster has no separate block item");
			test.assertTrue(cluster.getCloneItemStack(level, test.absolutePos(pos), test.getBlockState(pos)).is(variant.item()),
					"Pick block gives the matching grenade");

			var id = BuiltInRegistries.BLOCK.getKey(cluster).withPrefix("block/");
			for (int count : size.getPossibleValues())
				test.assertTrue(G3dResources.SERVER.get(id.withSuffix("_" + count)).isPresent(), "Missing G3D rig for " + id + "_" + count);

			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			test.useBlock(pos, player);
			test.assertValueEqual(test.getBlockState(pos).getValue(size), capacity - 1, "Using the pile removes one grenade");
			test.assertValueEqual(player.getInventory().countItem(variant.item()), 1, "The removed grenade returns to the player");

			var grenade = GadgetCharge.create(variant, level, Vec3.atBottomCenterOf(test.absolutePos(pos)).add(0, 0.8, 0), null);
			grenade.setDeltaMovement(0, -0.5, 0);
			level.addFreshEntity(grenade);
		}
		test.runAfterDelay(7, () -> {
			positions.forEach((variant, pos) -> test.assertValueEqual(test.getBlockState(pos).getValue(variant.cluster().sizeProperty()),
					CAPACITIES.get(variant), "An unprimed " + variant + " joins its matching pile"));
			test.setBlock(positions.get(Variant.CRYOBAN).below(), Blocks.AIR);
		});
		test.runAfterDelay(9, () -> {
			var pos = positions.get(Variant.CRYOBAN);
			test.assertBlockPresent(Blocks.AIR, pos);
			var falling = level.getEntitiesOfClass(GadgetCharge.class, new AABB(test.absolutePos(pos)).inflate(1),
					charge -> charge.variant() == Variant.CRYOBAN && !charge.isPrimed());
			test.assertValueEqual(falling.size(), CAPACITIES.get(Variant.CRYOBAN), "A pile without support releases all grenades unprimed");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void cryobanFreezesNearbyEntities(GameTestHelper test)
	{
		var level = test.getLevel();
		var pos = test.absolutePos(new BlockPos(1, 1, 1));
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(pos));
		var stack = Demolitions.CRYOBAN.toStack(2);
		player.setItemInHand(InteractionHand.OFF_HAND, stack);
		Demolitions.CRYOBAN.get().togglePrimed(level, player, stack);
		Demolitions.CRYOBAN.get().use(level, player, InteractionHand.OFF_HAND);
		test.assertValueEqual(stack.getCount(), 1, "Throwing CryoBan consumes one grenade");
		test.assertTrue(!stack.has(Demolitions.PRIMING_TIME.get()), "The stack left in the off hand is disarmed");
		var charge = level.getEntitiesOfClass(GadgetCharge.class, new AABB(pos).inflate(3), grenade -> grenade.variant() == Variant.CRYOBAN)
				.getFirst();
		test.assertTrue(charge.isPrimed(), "The thrown CryoBan carries the fuse");
		var withinReach = test.spawn(EntityType.PIG, new BlockPos(2, 1, 1));
		var outsideReach = test.spawn(EntityType.PIG, new BlockPos(4, 1, 4));
		charge.setPos(Vec3.atBottomCenterOf(pos));
		charge.arm(0);
		test.runAfterDelay(2, () -> {
			test.assertTrue(!charge.isAlive(), "The cold burst consumes the projectile");
			test.assertTrue(withinReach.isFullyFrozen() && withinReach.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The CryoBan freezes nearby mobs");
			test.assertTrue(!outsideReach.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "The effect stops at the burst radius");
			test.assertTrue(G3dResources.SERVER.get(Demolitions.id("item/cryoban_grenade")).orElseThrow().socket("entity_origin") != null,
					"The CryoBan item provides a projectile origin");
			test.succeed();
		});
	}

	@GameTest(template = "port_test_empty")
	public static void blastArmsWaterloggedInfernoCluster(GameTestHelper test)
	{
		var level = test.getLevel();
		var pos = new BlockPos(2, 1, 2);
		var absolute = test.absolutePos(pos);
		var at = Vec3.atBottomCenterOf(absolute);
		var cluster = Variant.INFERNO.cluster();
		test.setBlock(pos.below(), Blocks.OBSIDIAN);
		var state = cluster.defaultBlockState().setValue(cluster.sizeProperty(), 3).setValue(BlockStateProperties.WATERLOGGED, true);
		test.setBlock(pos, state);
		var blast = new Explosion(level, null, at.x, at.y, at.z, 1F, false, Explosion.BlockInteraction.DESTROY);
		state.onBlockExploded(level, absolute, blast);
		var charge = level.getEntitiesOfClass(GadgetCharge.class, new AABB(absolute), grenade -> grenade.variant() == Variant.INFERNO).getFirst();
		test.assertTrue(charge.isPrimed(), "A blast starts the pile's combined Inferno charge");
		test.assertValueEqual(charge.saveWithoutId(new CompoundTag()).getFloat("Power"), 3F, "The pile sets the power for the Inferno radius");
		charge.discard();

		test.setBlock(pos, state.setValue(cluster.sizeProperty(), 1));
		var player = test.makeMockPlayer(GameType.SURVIVAL);
		var hit = new BlockHitResult(at, Direction.UP, absolute, false);
		test.assertTrue(test.getBlockState(pos).useWithoutItem(level, player, hit).consumesAction(), "Picking up the final grenade consumes the interaction");
		test.assertBlockPresent(Blocks.WATER, pos);
		test.succeed();
	}

	private GrenadeGameTests()
	{
	}
}
