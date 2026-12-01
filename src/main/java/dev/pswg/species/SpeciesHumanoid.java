package dev.pswg.species;

import dev.pswg.species.Species.Appearance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class SpeciesHumanoid extends PathfinderMob implements SpeciesActor
{
	private static final EntityDataAccessor<CompoundTag> APPEARANCE = SynchedEntityData.defineId(SpeciesHumanoid.class, EntityDataSerializers.COMPOUND_TAG);
	private static final Appearance DEFAULT_APPEARANCE = Species.create("human", false);
	private final SpeciesAppearanceData look = new SpeciesAppearanceData(DEFAULT_APPEARANCE);

	public SpeciesHumanoid(EntityType<? extends SpeciesHumanoid> type, Level level)
	{
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes()
	{
		return Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.25);
	}

	@Override
	protected void registerGoals()
	{
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(3, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data)
	{
		super.defineSynchedData(data);
		data.define(APPEARANCE, new CompoundTag());
	}

	@Override public Appearance appearance() { return look.get(); }
	@Override public void appearance(Appearance appearance) { look.set(entityData, APPEARANCE, appearance); }

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key)
	{
		super.onSyncedDataUpdated(key);
		if (APPEARANCE.equals(key))
			look.update(entityData.get(APPEARANCE));
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand)
	{
		var result = editAppearance(this, player, hand);
		return result == InteractionResult.PASS ? super.mobInteract(player, hand) : result;
	}

	@Override public boolean removeWhenFarAway(double distance) { return false; }

	@Override
	public void addAdditionalSaveData(CompoundTag data)
	{
		super.addAdditionalSaveData(data);
		data.put("species", entityData.get(APPEARANCE));
	}

	@Override
	public void readAdditionalSaveData(CompoundTag data)
	{
		super.readAdditionalSaveData(data);
		entityData.set(APPEARANCE, data.getCompound("species"));
	}
}
