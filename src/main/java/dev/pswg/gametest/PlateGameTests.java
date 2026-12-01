package dev.pswg.gametest;

import com.mojang.authlib.GameProfile;
import dev.pswg.Galaxies;
import dev.pswg.container.GalaxiesItems;
import dev.pswg.plate.PlateBlock;
import dev.pswg.plate.PlateBlockEntity;
import dev.pswg.plate.PlateMeal;
import dev.pswg.plate.Plates;
import dev.pswg.rendering.p3d.P3dModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@GameTestHolder(Galaxies.MODID)
@PrefixGameTestTemplate(false)
public final class PlateGameTests
{
	private static final BlockPos PLATE_POS = new BlockPos(2, 1, 2);

	@GameTest(template = "port_test_empty")
	public static void plateEatsInOrderAndRecalculatesOccupancy(GameTestHelper test)
	{
		var player = player(test);
		var plate = createPlate(test);
		var cookie = GalaxiesItems.BANTHA_COOKIE.toStack(2);
		player.setItemInHand(InteractionHand.OFF_HAND, cookie);
		test.assertValueEqual(use(test, player, InteractionHand.MAIN_HAND, PLATE_POS), InteractionResult.PASS,
				"An empty main hand lets the offhand add food");
		test.assertTrue(use(test, player, InteractionHand.OFF_HAND, PLATE_POS).consumesAction(), "Offhand use adds a serving");
		test.assertValueEqual(cookie.getCount(), 1, "Adding a serving consumes one item");
		assertOccupancy(test, 1);

		var meat = GalaxiesItems.ROAST_KRAYT.toStack(2);
		player.setItemInHand(InteractionHand.MAIN_HAND, meat);
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		assertOccupancy(test, 9);
		var layers = PlateMeal.layout(plate.servings()).tiers();
		test.assertTrue(layers.size() == 2 && layers.get(1).size() == 1 && layers.get(1).getFirst().is(meat.getItem()),
				"The main course has its own tier above the cookie");

		var stick = new ItemStack(Items.STICK);
		player.setItemInHand(InteractionHand.MAIN_HAND, stick);
		player.getFoodData().setFoodLevel(4);
		player.getFoodData().setSaturation(0);
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		var food = meat.getFoodProperties(player);
		test.assertValueEqual(player.getFoodData().getFoodLevel(), 4 + food.nutrition(), "Eating applies the main course hunger");
		test.assertValueEqual(player.getFoodData().getSaturationLevel(), food.saturation(), "Eating applies the main course saturation");
		test.assertValueEqual(stick.getCount(), 1, "Eating does not use the untagged item");
		assertOccupancy(test, 1);
		test.assertTrue(plate.servings().getFirst().is(GalaxiesItems.BANTHA_COOKIE.get()), "The earlier serving remains");

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		assertOccupancy(test, 0);
		test.assertTrue(plate.servings().isEmpty(), "Empty-hand use eats the last serving");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void plateSneakUseAndBreakKeepServings(GameTestHelper test)
	{
		var level = test.getLevel();
		var absolute = test.absolutePos(PLATE_POS);
		var player = player(test);
		createPlate(test);
		var cookie = GalaxiesItems.BANTHA_COOKIE.toStack();
		cookie.set(DataComponents.CUSTOM_NAME, Component.literal("Saved cookie"));
		player.setItemInHand(InteractionHand.MAIN_HAND, cookie);
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		player.setItemInHand(InteractionHand.MAIN_HAND, GalaxiesItems.BANTHA_STEAK.toStack(2));
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		player.setShiftKeyDown(true);
		test.assertTrue(use(test, player, InteractionHand.MAIN_HAND, PLATE_POS).consumesAction(),
				"Sneak-use reaches the plate with a held item");
		assertOccupancy(test, 1);
		var bounds = new AABB(absolute).inflate(0.5);
		var taken = level.getEntitiesOfClass(ItemEntity.class, bounds);
		test.assertTrue(taken.size() == 1 && taken.getFirst().getItem().is(GalaxiesItems.BANTHA_STEAK.get()),
				"Sneak-use drops only the last serving");
		taken.getFirst().discard();

		player.setShiftKeyDown(false);
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		player.setShiftKeyDown(true);
		test.assertTrue(player.gameMode.destroyBlock(absolute), "The loaded plate breaks");
		test.assertBlockPresent(Blocks.AIR, PLATE_POS);
		var dropped = level.getEntitiesOfClass(ItemEntity.class, bounds);
		test.assertValueEqual(dropped.size(), 1, "Sneak-breaking yields a single packed plate");
		var itemEntity = dropped.getFirst();
		var packed = ItemStack.parse(level.registryAccess(), itemEntity.getItem().save(level.registryAccess())).orElseThrow();
		test.assertTrue(packed.is(Plates.ITEM.get()), "The packed item has the branch's plate item ID");
		itemEntity.discard();
		player.setItemInHand(InteractionHand.MAIN_HAND, packed);
		player.setShiftKeyDown(false);
		test.assertTrue(use(test, player, InteractionHand.MAIN_HAND, PLATE_POS.below()).consumesAction(),
				"Placing the packed item succeeds");
		assertOccupancy(test, 9);
		var placed = (PlateBlockEntity) level.getBlockEntity(absolute);
		test.assertTrue(placed.servings().size() == 2 && placed.servings().getFirst().has(DataComponents.CUSTOM_NAME)
				&& placed.servings().getLast().is(GalaxiesItems.BANTHA_STEAK.get()), "Placement restores the order and serving data");

		test.assertTrue(player.gameMode.destroyBlock(absolute), "The restored plate breaks normally");
		dropped = level.getEntitiesOfClass(ItemEntity.class, bounds);
		test.assertValueEqual(dropped.size(), 3, "Normal breaking drops the plate and two individual servings");
		test.assertTrue(dropped.stream().anyMatch(entity -> entity.getItem().is(Plates.ITEM.get())
				&& PlateMeal.carriedServings(entity.getItem()).isEmpty()), "The normal plate drop is empty");
		test.assertTrue(dropped.stream().anyMatch(entity -> entity.getItem().is(GalaxiesItems.BANTHA_COOKIE.get())
				&& entity.getItem().has(DataComponents.CUSTOM_NAME)), "Detached servings retain their components");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void plateContentsReplaceOnLoadAndSync(GameTestHelper test)
	{
		var plate = createPlate(test);
		var player = player(test);
		player.setItemInHand(InteractionHand.MAIN_HAND, GalaxiesItems.QRIKKI_BREAD.toStack());
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		player.setItemInHand(InteractionHand.MAIN_HAND, GalaxiesItems.WORRT_EGG.toStack());
		use(test, player, InteractionHand.MAIN_HAND, PLATE_POS);
		var registries = test.getLevel().registryAccess();
		var save = plate.saveWithFullMetadata(registries);
		for (int i = 0; i < 2; i++)
			plate.loadWithComponents(save, registries);
		test.assertValueEqual(plate.servings().size(), 2, "Repeated disk loads replace the contents");

		var observer = new PlateBlockEntity(plate.getBlockPos(), plate.getBlockState());
		var sync = plate.getUpdatePacket().getTag();
		for (int i = 0; i < 2; i++)
			observer.loadWithComponents(sync, registries);
		test.assertValueEqual(observer.servings().size(), 2, "Repeated synchronization replaces the contents");
		test.assertTrue(observer.servings().getLast().is(GalaxiesItems.WORRT_EGG.get()), "Synchronization keeps the serving order");
		observer.loadWithComponents(new CompoundTag(), registries);
		test.assertTrue(observer.servings().isEmpty(), "An empty update clears the observer's meal");
		test.succeed();
	}

	@GameTest(template = "port_test_empty")
	public static void plateSupportsAllAuthoredMealsAndFiveTiers(GameTestHelper test) throws IOException
	{
		var plate = createPlate(test);
		var player = test.makeMockPlayer(GameType.CREATIVE);
		player.getAbilities().instabuild = true;
		int mainCourses = 0;
		int servings = 0;
		for (var food : BuiltInRegistries.ITEM.getTag(Plates.PLATE_ITEMS).orElseThrow())
		{
			var stack = new ItemStack(food);
			servings++;
			if (stack.is(Plates.MAIN_COURSE))
				mainCourses++;
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			test.useBlock(PLATE_POS, player);
			test.assertValueEqual(stack.getCount(), 1, "Creative adds a serving without consuming the stack");
			test.assertTrue(plate.servings().size() == 1 && plate.servings().getFirst().is(stack.getItem()), "The plate accepts " + stack);
			var id = food.unwrapKey().orElseThrow().location();
			try (var input = Galaxies.class.getResourceAsStream("/assets/" + id.getNamespace() + "/models/block/food/" + id.getPath() + ".p3d"))
			{
				test.assertTrue(input != null, "The serving has its authored model");
				var bounds = P3dModel.read(input, true).modelBounds();
				test.assertTrue(bounds.getYsize() > 0, "The serving has visible height");
				if (stack.is(GalaxiesItems.COOKED_EOPIE_LOIN.get()))
					test.assertTrue(Math.abs(bounds.getYsize() - 3 / 16D) < 0.001, "Tier height uses the upright Eopie model");
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			test.useBlock(PLATE_POS, player);
		}
		test.assertValueEqual(servings, 23, "The plate tag contains the branch's complete menu");
		test.assertValueEqual(mainCourses, 7, "Seven servings are main courses");

		var survival = test.makeMockPlayer(GameType.SURVIVAL);
		var stack = GalaxiesItems.WORRT_EGG.toStack(16);
		survival.setItemInHand(InteractionHand.MAIN_HAND, stack);
		for (int i = 0; i < 16; i++)
			test.useBlock(PLATE_POS, survival);
		assertOccupancy(test, 15);
		test.assertValueEqual(stack.getCount(), 1, "A full plate rejects an extra serving");
		test.assertValueEqual(PlateMeal.layout(plate.servings()).tiers().stream().map(List::size).toList(),
				List.of(5, 4, 3, 2, 1), "All five tier capacities match the branch");
		test.succeed();
	}

	private static PlateBlockEntity createPlate(GameTestHelper test)
	{
		test.setBlock(PLATE_POS.below(), Blocks.STONE);
		test.setBlock(PLATE_POS, Plates.PLATE.get());
		return (PlateBlockEntity) test.getLevel().getBlockEntity(test.absolutePos(PLATE_POS));
	}

	private static ServerPlayer player(GameTestHelper test)
	{
		var level = test.getLevel();
		var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "plate-test"), ClientInformation.createDefault());
		player.setPos(Vec3.atBottomCenterOf(test.absolutePos(PLATE_POS.south(2))));
		return player;
	}

	private static InteractionResult use(GameTestHelper test, ServerPlayer player, InteractionHand hand, BlockPos pos)
	{
		var absolute = test.absolutePos(pos);
		var hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
		return player.gameMode.useItemOn(player, test.getLevel(), player.getItemInHand(hand), hand, hit);
	}

	private static void assertOccupancy(GameTestHelper test, int expected)
	{
		test.assertValueEqual(test.getBlockState(PLATE_POS).getValue(PlateBlock.FOOD_VALUE), expected, "The plate occupancy matches its servings");
	}

	private PlateGameTests()
	{
	}
}
