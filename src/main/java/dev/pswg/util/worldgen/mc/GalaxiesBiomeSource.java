package dev.pswg.util.worldgen.mc;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.pswg.util.worldgen.BiomeGenerator;
import dev.pswg.util.worldgen.TerrainGenerator;
import dev.pswg.util.worldgen.biome.BiomeList;
import dev.pswg.util.worldgen.biome.TerrainBiomes;
import dev.pswg.util.worldgen.biome.gen.system.CachingLayerSampler;
import dev.pswg.util.worldgen.biome.gen.system.LayerSampler;
import dev.pswg.util.worldgen.surface.CanyonSurfaceBuilder;
import java.util.stream.Stream;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Supplies Tatooine biomes from PSWG's layered biome sampler.
 */
public class GalaxiesBiomeSource extends BiomeSource
{
	public static final MapCodec<GalaxiesBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			RegistryOps.retrieveGetter(Registries.BIOME)
	).apply(instance, GalaxiesBiomeSource::new));

	private final BiomeGenerator backingGen = new BiomeGenerator(10000);
	private final LayerSampler canyonSurface = new CachingLayerSampler(1024,
			(x, z) -> TerrainGenerator.sampleSurfaceYAtQuart(this.backingGen, x, z));
	private final HolderGetter<Biome> biomes;

	protected GalaxiesBiomeSource(HolderGetter<Biome> biomes)
	{
		super();

		TerrainBiomes.init();
		this.biomes = biomes;
	}

	@Override
	protected MapCodec<? extends BiomeSource> codec()
	{
		return CODEC;
	}

	@Override
	protected Stream<Holder<Biome>> collectPossibleBiomes()
	{
		return Stream.concat(BiomeList.stream().map(biome -> biome.backing()), Stream.of(TerrainBiomes.TATOOINE_CANYON_HIGHLANDS))
				.map(this.biomes::getOrThrow);
	}

	/**
	 * Samples Tatooine's layered biome source in quart coordinates.
	 *
	 * @param sampler the cached climate sampler supplied by Minecraft
	 * @return the backing biome used by Minecraft
	 */
	@Override
	public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler)
	{
		var region = this.backingGen.getBiome(x, z);
		// Biome palettes represent the surface region for the whole column.
		if (region == TerrainBiomes.TATOOINE_CANYON && CanyonSurfaceBuilder.isHighland(this.canyonSurface.sample(x, z)))
			return this.biomes.getOrThrow(TerrainBiomes.TATOOINE_CANYON_HIGHLANDS);
		return this.biomes.getOrThrow(region.backing());
	}

	public BiomeGenerator getBackingGen()
	{
		return backingGen;
	}
}
