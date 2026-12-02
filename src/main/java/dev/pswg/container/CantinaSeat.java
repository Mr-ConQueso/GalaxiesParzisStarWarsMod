package dev.pswg.container;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CantinaSeat extends Entity
{
	private static final double SITTING_HIP_OFFSET = 0.67;
	private BlockState chair;

	public CantinaSeat(EntityType<?> type, Level level)
	{
		super(type, level);
		noPhysics = true;
	}

	static InteractionResult sit(Level level, BlockPos pos, BlockState chair, Player player, Direction facing)
	{
		if (player.isPassenger() || player.isSleeping() || player.isCrouching() || player.isSpectator())
			return InteractionResult.PASS;
		if (!(level instanceof ServerLevel server))
			return InteractionResult.SUCCESS;
		var type = DecorativeContent.SEAT.get();
		if (!server.getEntities(type, new AABB(pos), Entity::isAlive).isEmpty())
			return InteractionResult.CONSUME;

		var seat = new CantinaSeat(type, level);
		seat.chair = chair;
		seat.setPos(Vec3.upFromBottomCenterOf(pos, 0.44).relative(facing, 0.06));
		seat.setYRot(facing.toYRot());
		if (server.addFreshEntity(seat))
		{
			if (player.startRiding(seat))
			{
				player.setYRot(seat.getYRot());
				player.setYHeadRot(seat.getYRot());
				seat.positionRider(player);
			}
			else
				seat.discard();
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public void tick()
	{
		super.tick();
		if (!level().isClientSide && (!isVehicle() || level().getBlockState(blockPosition()) != chair))
		{
			ejectPassengers();
			discard();
		}
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move)
	{
		// The vanilla riding pose raises the hips above the player's position.
		move.accept(passenger, getX(), getY() - SITTING_HIP_OFFSET, getZ());
		passenger.setYBodyRot(getYRot());
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger)
	{
		var forward = Direction.fromYRot(getYRot());
		for (var direction : new Direction[] { forward, forward.getClockWise(), forward.getCounterClockWise(), forward.getOpposite() })
		{
			var drop = DismountHelper.findSafeDismountLocation(passenger.getType(), level(), blockPosition().relative(direction), true);
			if (drop != null)
				return drop;
		}
		return super.getDismountLocationForPassenger(passenger);
	}

	@Override protected boolean canAddPassenger(Entity passenger) { return passenger instanceof Player && super.canAddPassenger(passenger); }
	@Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
	@Override protected void readAdditionalSaveData(CompoundTag tag) {}
	@Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
