package dev.pswg.species;

import com.swbb.entity.base.SwbbVillagerEntity;
import dev.pswg.species.Species.Appearance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

final class SwbbSpeciesHumanoid extends SwbbVillagerEntity implements SpeciesActor
{
	private static final EntityDataAccessor<CompoundTag> APPEARANCE = SynchedEntityData.defineId(SwbbSpeciesHumanoid.class, EntityDataSerializers.COMPOUND_TAG);
	private static final Appearance DEFAULT_APPEARANCE = Species.create("human", false);
	private final SpeciesAppearanceData look = new SpeciesAppearanceData(DEFAULT_APPEARANCE);

	SwbbSpeciesHumanoid(EntityType<? extends SwbbSpeciesHumanoid> type, Level level)
	{
		super(type, level);
	}

	static EntityType<SwbbSpeciesHumanoid> type()
	{
		return SpeciesItems.humanoidType(SwbbSpeciesHumanoid::new);
	}

	public static AttributeSupplier.Builder createAttributes()
	{
		return villagerAttributes(20, 0.27);
	}

	@Override protected int variantCount() { return 1; }

	@Override protected Component getTypeName() { return getType().getDescription(); }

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
	public InteractionResult mobInteract(Player player, InteractionHand hand)
	{
		var result = editAppearance(this, player, hand);
		if (result == InteractionResult.PASS && hand == InteractionHand.MAIN_HAND)
			result = editAppearance(this, player, InteractionHand.OFF_HAND);
		return result == InteractionResult.PASS ? super.mobInteract(player, hand) : result;
	}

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
