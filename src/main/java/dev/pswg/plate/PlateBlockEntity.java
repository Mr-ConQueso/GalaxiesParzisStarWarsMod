package dev.pswg.plate;

import dev.pswg.GalaxiesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class PlateBlockEntity extends BlockEntity
{
	private List<ItemStack> servings = List.of();

	public PlateBlockEntity(BlockPos pos, BlockState state)
	{
		super(Plates.ENTITY.get(), pos, state);
	}

	public List<ItemStack> servings()
	{
		return servings;
	}

	ItemStack top()
	{
		return servings.isEmpty() ? ItemStack.EMPTY : servings.getLast();
	}

	boolean addServing(ItemStack stack)
	{
		var next = new ArrayList<>(servings);
		next.add(stack.copyWithCount(1));
		if (PlateMeal.layout(next).occupancy() > GalaxiesConfig.PLATE_CAPACITY.getAsInt())
			return false;
		servings = List.copyOf(next);
		setChanged();
		return true;
	}

	void removeServing()
	{
		servings = List.copyOf(servings.subList(0, servings.size() - 1));
		setChanged();
	}

	ItemContainerContents packedContents()
	{
		return ItemContainerContents.fromItems(servings);
	}

	private int occupancy()
	{
		return Math.min(PlateMeal.CAPACITY, PlateMeal.layout(servings).occupancy());
	}

	@Override
	public void onLoad()
	{
		super.onLoad();
		if (level instanceof ServerLevel && getBlockState().getValue(PlateBlock.FOOD_VALUE) != occupancy())
			setChanged();
	}

	@Override
	public void setChanged()
	{
		super.setChanged();
		if (level instanceof ServerLevel server && !isRemoved() && server.getBlockEntity(worldPosition) == this)
		{
			var state = getBlockState();
			var updated = state.setValue(PlateBlock.FOOD_VALUE, occupancy());
			if (updated != state)
				server.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
			else
				server.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, NonNullList.copyOf(servings), registries);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.loadAdditional(tag, registries);
		var items = NonNullList.withSize(PlateMeal.CAPACITY, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items, registries);
		servings = PlateMeal.servings(items.stream());
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput components)
	{
		super.applyImplicitComponents(components);
		servings = PlateMeal.servings(components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream());
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder components)
	{
		super.collectImplicitComponents(components);
		if (!servings.isEmpty())
			components.set(DataComponents.CONTAINER, packedContents());
	}

	@Override
	public void removeComponentsFromTag(CompoundTag tag)
	{
		tag.remove("Items");
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries)
	{
		return saveWithoutMetadata(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
