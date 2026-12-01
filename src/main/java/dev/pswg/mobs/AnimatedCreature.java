package dev.pswg.mobs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

public final class AnimatedCreature extends PathfinderMob
{
	private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(AnimatedCreature.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(AnimatedCreature.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> ACTION_START = SynchedEntityData.defineId(AnimatedCreature.class, EntityDataSerializers.LONG);
	public static final int PUFF_TICKS = 65;
	public static final int INFLATE_TICKS = 15;

	private final Kind kind;
	private long actionEnd;
	private long nextIdleAction;

	AnimatedCreature(EntityType<? extends PathfinderMob> type, Level level, Kind kind)
	{
		super(type, level);
		this.kind = kind;
	}

	public enum Kind
	{
		CORELLIAN_HOUND("corellian_hound", 2), PUFFER_PIG("puffer_pig", 1), LOTH_CAT("loth_cat", 6);

		public final String id;
		public final int skins;

		Kind(String id, int skins)
		{
			this.id = id;
			this.skins = skins;
		}
	}

	public enum Action { NONE, SNIFF, SIT, IDLE_ALT, PUFF }

	public Kind kind() { return kind; }
	public int variant() { return entityData.get(VARIANT); }
	public Action action() { return Action.values()[entityData.get(ACTION)]; }
	public float actionAge(float partial) { return Math.max(0, level().getGameTime() - entityData.get(ACTION_START) + partial); }

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data)
	{
		super.defineSynchedData(data);
		data.define(VARIANT, 0).define(ACTION, 0).define(ACTION_START, 0L);
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
	                                    @Nullable SpawnGroupData group)
	{
		entityData.set(VARIANT, random.nextInt(kind.skins));
		return super.finalizeSpawn(level, difficulty, reason, group);
	}

	@Override
	protected void registerGoals()
	{
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.8));
		goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(3, new RandomLookAroundGoal(this));
	}

	@Override
	public boolean hurt(DamageSource source, float amount)
	{
		boolean hurt = super.hurt(source, amount);
		if (hurt && !level().isClientSide && isAlive())
		{
			if (kind == Kind.PUFFER_PIG)
				startAction(Action.PUFF, PUFF_TICKS);
			else
				startAction(Action.NONE, 0);
		}
		return hurt;
	}

	@Override
	public void tick()
	{
		super.tick();
		if (!level().isClientSide && action() != Action.NONE && level().getGameTime() >= actionEnd)
			startAction(Action.NONE, 0);
	}

	@Override
	protected void customServerAiStep()
	{
		super.customServerAiStep();
		if (action() != Action.NONE)
		{
			if (action() != Action.PUFF)
				getNavigation().stop();
			return;
		}
		if (level().getGameTime() < nextIdleAction || !onGround() || isInWater() || !getNavigation().isDone() || isPanicking())
			return;
		if (kind == Kind.LOTH_CAT)
			startAction(Action.SIT, 60);
		else if (kind == Kind.PUFFER_PIG)
			startAction(Action.SNIFF, 40);
		else
			switch (random.nextInt(3))
			{
				case 0 -> startAction(Action.SIT, 80);
				case 1 -> startAction(Action.SNIFF, 40);
				default -> startAction(Action.IDLE_ALT, 80);
			}
	}

	private void startAction(Action action, int duration)
	{
		long start = level().getGameTime();
		entityData.set(ACTION_START, start);
		entityData.set(ACTION, action.ordinal());
		actionEnd = start + duration;
		nextIdleAction = actionEnd + random.nextIntBetweenInclusive(100, 240);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag)
	{
		super.addAdditionalSaveData(tag);
		tag.putInt("Variant", variant());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag)
	{
		super.readAdditionalSaveData(tag);
		entityData.set(VARIANT, Mth.clamp(tag.getInt("Variant"), 0, kind.skins - 1));
	}
}
