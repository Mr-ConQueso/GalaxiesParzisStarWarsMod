package dev.pswg.util.worldgen.biome.gen;

import dev.pswg.util.worldgen.biome.gen.system.BiomeSampler;
import dev.pswg.util.worldgen.biome.gen.system.CachingLayerContext;
import dev.pswg.util.worldgen.biome.gen.system.CachingLayerSampler;
import dev.pswg.util.worldgen.biome.gen.system.InitLayer;
import dev.pswg.util.worldgen.biome.gen.system.LayerFactory;

public final class LayersStack
{
	public static BiomeSampler create(long seed, int scaleCount, InitLayer initialLayer)
	{
		LayerFactory<CachingLayerSampler> factory = initialLayer.create(new CachingLayerContext(25, seed, seed));

		for (int i = 0; i < scaleCount; i++)
		{
			factory = ScaleLayer.INSTANCE.create(new CachingLayerContext(25, seed, 20 + i), factory);
		}

		return new BiomeSampler(factory.make());
	}
}
