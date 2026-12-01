package dev.pswg.species;

import dev.pswg.species.Species.Appearance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Mannequin extends ArmorStand implements SpeciesActor
{
	private static final EntityDataAccessor<CompoundTag> APPEARANCE = SynchedEntityData.defineId(Mannequin.class, EntityDataSerializers.COMPOUND_TAG);
	private final SpeciesAppearanceData look = new SpeciesAppearanceData(Species.DEFAULT);

	public Mannequin(EntityType<? extends ArmorStand> type, Level level) { super(type, level); }

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data)
	{
		super.defineSynchedData(data);
		data.define(APPEARANCE, new CompoundTag());
	}

	@Override public Appearance appearance() { return look.get(); }

	@Override public boolean canEditAppearance() { return !isMarker(); }

	@Override public void appearance(Appearance appearance) { look.set(entityData, APPEARANCE, appearance); }

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key)
	{
		super.onSyncedDataUpdated(key);
		if (APPEARANCE.equals(key))
			look.update(entityData.get(APPEARANCE));
	}

	@Override
	public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand)
	{
		var result = editAppearance(this, player, hand);
		return result == InteractionResult.PASS ? super.interactAt(player, hit, hand) : result;
	}

	@Override public ItemStack getPickResult() { return new ItemStack(SpeciesItems.MANNEQUIN.get()); }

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
