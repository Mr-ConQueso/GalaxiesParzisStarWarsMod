package dev.pswg.gadgets;

import dev.pswg.block.WaterloggableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChargeClusterBlock extends WaterloggableBlock
{
	private static final IntegerProperty SIZE_3 = IntegerProperty.create("cluster_size", 1, 3);
	private static final IntegerProperty SIZE_4 = IntegerProperty.create("cluster_size", 1, 4);
	private static final IntegerProperty SIZE_5 = IntegerProperty.create("cluster_size", 1, 5);
	private final Demolitions.Variant variant;
	private final VoxelShape[] shapes;
	private final int capacity;

	private ChargeClusterBlock(Demolitions.Variant variant, VoxelShape[] shapes, int capacity)
	{
		super(Properties.of().instabreak().noOcclusion().noLootTable());
		this.variant = variant;
		this.shapes = shapes;
		this.capacity = capacity;
		registerDefaultState(defaultBlockState().setValue(sizeProperty(), 1));
	}

	static ChargeClusterBlock create(Demolitions.Variant variant, VoxelShape[] shapes, int capacity)
	{
		// Block builds its state definition before the constructor can set instance fields.
		return switch (shapes.length)
		{
			case 3 -> new ChargeClusterBlock(variant, shapes, capacity)
			{
				@Override public IntegerProperty sizeProperty() { return SIZE_3; }
			};
			case 4 -> new ChargeClusterBlock(variant, shapes, capacity)
			{
				@Override public IntegerProperty sizeProperty() { return SIZE_4; }
			};
			case 5 -> new ChargeClusterBlock(variant, shapes, capacity);
			default -> throw new IllegalArgumentException("Invalid grenade cluster shapes for " + variant);
		};
	}

	public IntegerProperty sizeProperty()
	{
		return SIZE_5;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		super.createBlockStateDefinition(builder);
		builder.add(sizeProperty());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
	{
		return shapes[state.getValue(sizeProperty()) - 1];
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
	{
		var below = pos.below();
		return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos)
	{
		if (side == Direction.DOWN && !canSurvive(state, level, pos))
			level.scheduleTick(pos, this, 1);
		return super.updateShape(state, side, neighbor, level, pos, neighborPos);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random)
	{
		if (canSurvive(state, level, pos) || !level.removeBlock(pos, false))
			return;
		for (int i = 0; i < state.getValue(sizeProperty()); i++)
		{
			var charge = GadgetCharge.create(variant, level, Vec3.atBottomCenterOf(pos), null);
			charge.setDeltaMovement((random.nextInt(15) - 7) / 100F, -0.1, (random.nextInt(15) - 7) / 100F);
			level.addFreshEntity(charge);
		}
	}

	private boolean addToCluster(Level level, BlockPos pos, BlockState state)
	{
		var size = sizeProperty();
		int count = state.getValue(size);
		return count < capacity && level.setBlockAndUpdate(pos, state.setValue(size, count + 1));
	}

	boolean tryMerge(ServerLevel level, BlockPos pos, GadgetCharge charge)
	{
		var state = level.getBlockState(pos);
		if (!charge.canEnterCluster(variant) || !state.is(this) || !canSurvive(state, level, pos)
				|| !addToCluster(level, pos, state))
			return false;
		charge.discard();
		return true;
	}

	void settle(ServerLevel level, BlockPos pos, GadgetCharge charge)
	{
		if (tryMerge(level, pos, charge))
			return;

		var state = level.getBlockState(pos);
		if (!state.isAir() && !state.is(Blocks.WATER))
		{
			pos = pos.above();
			state = level.getBlockState(pos);
		}
		boolean waterlogged = state.is(Blocks.WATER) && state.getFluidState().isSource();
		var cluster = defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, waterlogged);
		if ((state.isAir() || waterlogged) && canSurvive(cluster, level, pos) && level.setBlockAndUpdate(pos, cluster))
			charge.discard();
	}

	@Override
	protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity)
	{
		if (level instanceof ServerLevel server && entity instanceof GadgetCharge charge)
			tryMerge(server, pos, charge);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
	                                          Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && player.getOffhandItem().is(variant.item()))
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		if (!stack.is(variant.item()))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (player.isShiftKeyDown() || stack.has(Demolitions.PRIMING_TIME.get()) || state.getValue(sizeProperty()) >= capacity)
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide && addToCluster(level, pos, state))
			stack.consume(1, player);
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
	{
		if (!level.isClientSide)
		{
			if (!player.addItem(new ItemStack(variant.item())))
				return InteractionResult.PASS;
			var size = sizeProperty();
			int count = state.getValue(size);
			if (count == 1)
				level.removeBlock(pos, false);
			else
				level.setBlockAndUpdate(pos, state.setValue(size, count - 1));
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state)
	{
		return new ItemStack(variant.item());
	}

	@Override
	public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion)
	{
		super.onBlockExploded(state, level, pos, explosion);
		if (level instanceof ServerLevel server)
			detonate(state, server, pos, explosion.getIndirectSourceEntity());
	}

	public void detonate(BlockState state, ServerLevel level, BlockPos pos, LivingEntity owner)
	{
		int count = state.getValue(sizeProperty());
		float power = switch (variant)
		{
			case THERMAL -> count + 4;
			case FRAGMENTATION, IMPACT, INFERNO -> count / 2 + 2;
			case CRYOBAN -> variant.basePower() + count - 1;
			default -> count;
		};
		var charge = GadgetCharge.create(variant, level, Vec3.atBottomCenterOf(pos), owner);
		charge.arm(0);
		charge.setPower(power);
		level.addFreshEntity(charge);
	}
}
