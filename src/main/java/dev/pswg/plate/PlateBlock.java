package dev.pswg.plate;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

public final class PlateBlock extends BaseEntityBlock
{
	public static final IntegerProperty FOOD_VALUE = IntegerProperty.create("food_value", 0, PlateMeal.CAPACITY);
	private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 1, 14);
	private static final MapCodec<PlateBlock> CODEC = simpleCodec(PlateBlock::new);

	PlateBlock(Properties properties)
	{
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FOOD_VALUE, 0));
	}

	@Override
	protected MapCodec<PlateBlock> codec()
	{
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		builder.add(FOOD_VALUE);
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new PlateBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return SHAPE;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
	                                           Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (!(level.getBlockEntity(pos) instanceof PlateBlockEntity plate))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		var top = plate.top();
		if (player.isShiftKeyDown())
		{
			if (top.isEmpty())
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (level instanceof ServerLevel server)
			{
				var dropped = new ItemEntity(server, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, top.copy());
				dropped.setDefaultPickUpDelay();
				if (server.addFreshEntity(dropped))
					plate.removeServing();
			}
			return ItemInteractionResult.sidedSuccess(level.isClientSide);
		}

		if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && player.getOffhandItem().is(Plates.PLATE_ITEMS))
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		if (stack.is(Plates.PLATE_ITEMS))
		{
			if (level instanceof ServerLevel && stack.getFoodProperties(player) != null && plate.addServing(stack))
				stack.consume(1, player);
			// A full plate leaves the serving in hand and takes priority over using the held food.
			return ItemInteractionResult.CONSUME;
		}

		var food = top.getFoodProperties(player);
		if (food == null)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (level instanceof ServerLevel server)
		{
			plate.removeServing();
			player.getFoodData().eat(food);
			server.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1, 1);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params)
	{
		var drops = super.getDrops(state, params);
		if (drops.isEmpty() || !(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PlateBlockEntity plate)
				|| plate.servings().isEmpty())
			return drops;
		if (params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof Player player && player.isShiftKeyDown())
			for (var drop : drops)
				if (Plates.isPlate(drop))
				{
					drop.set(DataComponents.CONTAINER, plate.packedContents());
					return drops;
				}
		var unpacked = new ArrayList<>(drops);
		plate.servings().forEach(serving -> unpacked.add(serving.copy()));
		return unpacked;
	}

	@Override
	public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid)
	{
		var plate = level.getBlockEntity(pos);
		boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
		if (removed && !willHarvest && player.isCreative() && level instanceof ServerLevel)
			dropResources(state, level, pos, plate, player, ItemStack.EMPTY);
		return removed;
	}
}
