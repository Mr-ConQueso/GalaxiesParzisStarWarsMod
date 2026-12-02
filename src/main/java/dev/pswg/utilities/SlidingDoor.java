package dev.pswg.utilities;

import dev.pswg.item.DoorInsertItem;
import dev.pswg.util.VoxelShapeUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class SlidingDoor extends WaterloggedUtility
{
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	public static final IntegerProperty INSERT = IntegerProperty.create("door_color", 0, 16);
	private static final int ANIMATION_TICKS = 10;
	private static final VoxelShape[][] OUTLINE = frameShapes(true, 4);
	private static final VoxelShape[][] COLLISION = frameShapes(false, 4);

	public SlidingDoor(Properties properties)
	{
		super(properties.dynamicShape());
		var state = defaultBlockState().setValue(FACING, Direction.EAST).setValue(HALF, DoubleBlockHalf.LOWER)
				.setValue(OPEN, acceptsInsert()).setValue(POWERED, false);
		registerDefaultState(acceptsInsert() ? state.setValue(INSERT, 0) : state);
	}

	private static VoxelShape[][] frameShapes(boolean outline, int inset)
	{
		var shapes = new VoxelShape[2][4];
		var posts = Shapes.or(Block.box(inset, 0, 0, 16 - inset, 16, 1), Block.box(inset, 0, 15, 16 - inset, 16, 16));
		for (var half : DoubleBlockHalf.values())
		{
			boolean upper = half == DoubleBlockHalf.UPPER;
			var trim = Block.box(inset, upper ? 15 : 0, 0, 16 - inset, upper ? 16 : 1, 16);
			var frame = outline ? Shapes.or(posts, trim) : posts;
			for (int rotation = 0; rotation < 4; rotation++)
				shapes[half.ordinal()][rotation] = VoxelShapeUtil.rotate(frame, rotation);
		}
		return shapes;
	}

	public static DyeColor color(BlockState state)
	{
		int color = state.getOptionalValue(INSERT).orElse(0);
		return color == 0 ? null : DyeColor.byId(color - 1);
	}

	protected boolean acceptsInsert() { return true; }
	public float panelScale() { return 0.625F; }
	public float panelTravel() { return 1.352F; }
	public float panelClipEdge() { return 0.7F; }
	private boolean hasPanel(BlockState state) { return !acceptsInsert() || color(state) != null; }

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder)
	{
		super.createBlockStateDefinition(builder);
		builder.add(FACING, HALF, OPEN, POWERED);
		if (acceptsInsert())
			builder.add(INSERT);
	}
	@Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
	@Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
	@Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return shape(state, world, pos, OUTLINE); }
	@Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return shape(state, world, pos, COLLISION); }
	@Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new Animation(pos, state) : null; }
	@Override protected boolean isPathfindable(BlockState state, PathComputationType path) { return state.getValue(OPEN) && path != PathComputationType.WATER; }

	protected final VoxelShape shape(BlockState state, BlockGetter world, BlockPos pos, VoxelShape[][] frames)
	{
		var half = state.getValue(HALF);
		int rotation = (state.getValue(FACING).get2DDataValue() + 1) % 4;
		var frame = frames[half.ordinal()][rotation];
		if (!hasPanel(state))
			return frame;
		float openness = world.getBlockEntity(lower(state, pos)) instanceof Animation animation
				? animation.openness(0) : state.getValue(OPEN) ? 1 : 0;
		boolean upper = half == DoubleBlockHalf.UPPER;
		double edge = 1 + openness * panelTravel() * panelScale() * 16;
		var panel = Block.box(6, upper ? 0 : 1, edge, 10, upper ? 15 : 16, 15);
		return Shapes.or(frame, VoxelShapeUtil.rotate(panel, rotation));
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos)
	{
		var below = pos.below();
		return state.getValue(HALF) == DoubleBlockHalf.UPPER ? level.getBlockState(below).is(this)
				: level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context)
	{
		var pos = context.getClickedPos();
		var world = context.getLevel();
		if (pos.getY() >= world.getMaxBuildHeight() - 1 || !world.getBlockState(pos.above()).canBeReplaced(context))
			return null;
		boolean powered = world.hasNeighborSignal(pos) || world.hasNeighborSignal(pos.above());
		return super.getStateForPlacement(context).setValue(FACING, context.getHorizontalDirection())
				.setValue(POWERED, powered).setValue(OPEN, acceptsInsert() || powered);
	}

	@Override
	public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack)
	{
		var top = pos.above();
		world.setBlock(top, state.setValue(HALF, DoubleBlockHalf.UPPER).setValue(WATERLOGGED, world.getFluidState(top).is(Fluids.WATER)), Block.UPDATE_ALL);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction face, BlockState neighbor, LevelAccessor world, BlockPos pos, BlockPos neighborPos)
	{
		var updated = super.updateShape(state, face, neighbor, world, pos, neighborPos);
		boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
		if (face == (lower ? Direction.UP : Direction.DOWN))
		{
			if (neighbor.is(this) && state.getValue(HALF) != neighbor.getValue(HALF))
				return neighbor.setValue(HALF, state.getValue(HALF)).setValue(WATERLOGGED, state.getValue(WATERLOGGED));
			return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
		}
		if (lower && face == Direction.DOWN && !state.canSurvive(world, pos))
			return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
		return updated;
	}

	@Override
	public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player)
	{
		if (!world.isClientSide && state.getValue(HALF) == DoubleBlockHalf.UPPER && (player.isCreative() || !player.hasCorrectToolForDrops(state)))
		{
			var bottom = pos.below();
			var lower = world.getBlockState(bottom);
			if (lower.is(this) && lower.getValue(HALF) == DoubleBlockHalf.LOWER)
				world.setBlock(bottom, lower.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(),
						Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}
		return super.playerWillDestroy(world, pos, state, player);
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit)
	{
		if (hasPanel(state) || !(stack.getItem() instanceof DoorInsertItem insert))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!world.isClientSide && player.mayBuild())
		{
			var bottom = lower(state, pos);
			var lower = world.getBlockState(bottom);
			if (lower.is(this) && color(lower) == null)
			{
				world.setBlock(bottom, lower.setValue(INSERT, insert.getColor().getId() + 1).setValue(OPEN, lower.getValue(POWERED)), Block.UPDATE_ALL);
				stack.consume(1, player);
			}
		}
		return ItemInteractionResult.sidedSuccess(world.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player, BlockHitResult hit)
	{
		if (!hasPanel(state))
			return InteractionResult.PASS;
		if (!world.isClientSide)
		{
			var bottom = lower(state, pos);
			var lower = world.getBlockState(bottom);
			if (lower.is(this)) change(world, bottom, lower, !lower.getValue(OPEN), lower.getValue(POWERED), player);
		}
		return InteractionResult.sidedSuccess(world.isClientSide);
	}

	@Override
	protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block source, BlockPos sourcePos, boolean moving)
	{
		if (world.isClientSide || source == this) return;
		var bottom = lower(state, pos);
		var lower = world.getBlockState(bottom);
		if (!lower.is(this)) return;
		boolean powered = world.hasNeighborSignal(bottom) || world.hasNeighborSignal(bottom.above());
		if (powered != lower.getValue(POWERED)) change(world, bottom, lower, !hasPanel(lower) || powered, powered, null);
	}

	private static BlockPos lower(BlockState state, BlockPos pos) { return state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below(); }

	private static void change(Level world, BlockPos pos, BlockState state, boolean open, boolean powered, Player player)
	{
		boolean moving = state.getValue(OPEN) != open;
		var animation = world.getBlockEntity(pos) instanceof Animation value ? value : null;
		float from = moving && animation != null ? animation.openness(0) : 0;
		world.setBlock(pos, state.setValue(OPEN, open).setValue(POWERED, powered), Block.UPDATE_ALL);
		if (moving)
		{
			if (animation != null)
				animation.begin(from, open);
			world.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.65F, 1.15F);
			world.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
		}
	}

	public static final class Imperial extends SlidingDoor
	{
		private static final VoxelShape[][] OUTLINE = frameShapes(true, 0);
		private static final VoxelShape[][] COLLISION = frameShapes(false, 0);

		public Imperial(Properties properties) { super(properties); }
		@Override protected boolean acceptsInsert() { return false; }
		@Override public float panelScale() { return 1; }
		@Override public float panelTravel() { return 0.875F; }
		@Override public float panelClipEdge() { return 0.4375F; }
		@Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return shape(state, world, pos, OUTLINE); }
		@Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return shape(state, world, pos, COLLISION); }
	}

	public static final class Animation extends BlockEntity
	{
		private long start = Long.MIN_VALUE;
		private float from;
		private boolean opening;

		public Animation(BlockPos pos, BlockState state) { super(LegacyUtilities.DOOR_ENTITY.get(), pos, state); }

		void begin(float from, boolean open)
		{
			this.from = from;
			opening = open;
			start = level.getGameTime();
			setChanged();
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}

		public float openness(float partial)
		{
			if (level == null || start == Long.MIN_VALUE || level.getGameTime() - start >= ANIMATION_TICKS)
				return getBlockState().getValue(OPEN) ? 1 : 0;
			float t = Mth.clamp((level.getGameTime() - start + partial) / ANIMATION_TICKS, 0, 1);
			float remaining = 1 - t;
			float eased = opening ? 1 - remaining * remaining * remaining : t * t * t;
			return Mth.lerp(eased, from, opening ? 1 : 0);
		}

		@Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
		{
			super.saveAdditional(tag, registries);
			if (start != Long.MIN_VALUE)
			{
				tag.putLong("start", start);
				tag.putFloat("from", from);
				tag.putBoolean("opening", opening);
			}
		}
		@Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
		{
			super.loadAdditional(tag, registries);
			start = tag.contains("start") ? tag.getLong("start") : Long.MIN_VALUE;
			from = tag.getFloat("from");
			opening = tag.getBoolean("opening");
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
		@Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
	}
}
