package dev.pswg.species;

import dev.pswg.species.Species.Appearance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;

final class SpeciesAppearanceData
{
	private final Appearance fallback;
	private Appearance appearance;

	SpeciesAppearanceData(Appearance fallback)
	{
		this.fallback = fallback;
		appearance = fallback;
	}

	Appearance get() { return appearance; }

	void set(SynchedEntityData data, EntityDataAccessor<CompoundTag> key, Appearance value)
	{
		Species.validate(value).ifPresent(verified -> {
			var selected = verified.profile() == null ? fallback : verified;
			var encoded = (CompoundTag) Appearance.CODEC.encodeStart(NbtOps.INSTANCE, selected).getOrThrow();
			data.set(key, encoded);
		});
	}

	void update(CompoundTag data)
	{
		appearance = Appearance.CODEC.parse(NbtOps.INSTANCE, data).result()
				.flatMap(Species::validate).filter(value -> value.profile() != null).orElse(fallback);
	}
}
