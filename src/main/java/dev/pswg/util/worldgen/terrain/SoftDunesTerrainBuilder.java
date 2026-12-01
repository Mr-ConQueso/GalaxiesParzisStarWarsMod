package dev.pswg.util.worldgen.terrain;

import dev.pswg.util.worldgen.noise.OctaveNoise;

import java.util.Random;

public class SoftDunesTerrainBuilder extends TerrainBuilder
{
	private final OctaveNoise noise;

	public SoftDunesTerrainBuilder()
	{
		long seed = 100;
		this.noise = new OctaveNoise(3, new Random(seed), 16.0, 12.0, 1.0, 2.0, 2.0);
	}

	@Override
	public double build(int x, int y, int z)
	{
		// Shift the full profile up 29 blocks on the eight-block density grid.
		double duneY = y - 29.0 / 8.0;
		var localNoiseX = noise.normalizedSample(x / 5f, duneY / 4 - 1000, z / 5f);
		var localNoiseZ = noise.normalizedSample(x / 5f, duneY / 4 - 2000, z / 5f);

		return noise.sample(x - localNoiseX * 100, duneY, z - localNoiseZ * 100) + (-duneY + 6) / 1.4f;
	}
}
