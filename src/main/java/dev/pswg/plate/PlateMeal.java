package dev.pswg.plate;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public record PlateMeal(int occupancy, List<List<ItemStack>> tiers)
{
	public static final int CAPACITY = 15;
	private static final int BASE_TIER_CAPACITY = 5;

	public static PlateMeal layout(List<ItemStack> servings)
	{
		var tiers = new ArrayList<List<ItemStack>>();
		var tier = new ArrayList<ItemStack>(BASE_TIER_CAPACITY);
		int occupied = 0;
		for (var serving : servings)
		{
			boolean mainCourse = serving.is(Plates.MAIN_COURSE);
			// A main course sits alone. Close any partially filled tier below it.
			if (mainCourse && !tier.isEmpty())
			{
				occupied += tierCapacity(tiers.size());
				tiers.add(List.copyOf(tier));
				tier.clear();
			}
			int capacity = tierCapacity(tiers.size());
			tier.add(serving);
			if (mainCourse || tier.size() == capacity)
			{
				occupied += capacity;
				tiers.add(List.copyOf(tier));
				tier.clear();
			}
		}
		occupied += tier.size();
		if (!tier.isEmpty())
			tiers.add(List.copyOf(tier));
		return new PlateMeal(occupied, List.copyOf(tiers));
	}

	private static int tierCapacity(int index)
	{
		// If a datapack retags food in a saved meal, keep the extra servings accessible.
		return Math.max(1, BASE_TIER_CAPACITY - index);
	}

	public static List<ItemStack> carriedServings(ItemStack plate)
	{
		return servings(plate.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream());
	}

	static List<ItemStack> servings(Stream<ItemStack> items)
	{
		return items.filter(stack -> !stack.isEmpty()).limit(CAPACITY)
				.map(stack -> stack.copyWithCount(1)).toList();
	}
}
