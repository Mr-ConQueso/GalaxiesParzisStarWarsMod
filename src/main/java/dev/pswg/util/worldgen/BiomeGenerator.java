package dev.pswg.util.worldgen;

import dev.pswg.util.worldgen.biome.BiomeList;
import dev.pswg.util.worldgen.biome.TerrainBiome;
import dev.pswg.util.worldgen.biome.TerrainBiomes;
import dev.pswg.util.worldgen.biome.gen.LayersStack;
import dev.pswg.util.worldgen.biome.gen.impl.TestLayer;
import dev.pswg.util.worldgen.biome.gen.system.BiomeSampler;

public class BiomeGenerator
{
	private final BiomeSampler regions;
	private final BiomeSampler dunes;

	public BiomeGenerator(long seed)
	{
		this.regions = LayersStack.create(seed, 7, new TestLayer());
		this.dunes = LayersStack.create(seed + 1, 5, (context, x, z) -> {
			var biome = switch (context.nextInt(4))
			{
				case 0 -> TerrainBiomes.TATOOINE_CRAGGY_DUNES;
				case 1 -> TerrainBiomes.TATOOINE_SOFT_DUNES;
				default -> TerrainBiomes.TATOOINE_DUNE_SEA;
			};
			return BiomeList.getId(biome);
		});
	}

	public TerrainBiome getBiome(int x, int z)
	{
		var region = this.regions.get(x, z);
		// Subdivide the Dune Sea after sampling the larger regions.
		return region == TerrainBiomes.TATOOINE_DUNE_SEA ? this.dunes.get(x, z) : region;
	}
}
