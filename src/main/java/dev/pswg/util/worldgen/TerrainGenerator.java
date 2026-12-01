package dev.pswg.util.worldgen;

import dev.pswg.util.worldgen.biome.TerrainBiome;
import dev.pswg.util.worldgen.decoration.ConfiguredDecoration;
import dev.pswg.util.worldgen.mc.MinecraftChunkView;
import dev.pswg.util.worldgen.terrain.TerrainBuilder;
import dev.pswg.util.worldgen.world.ChunkView;
import dev.pswg.util.worldgen.world.WorldGenView;
import it.unimi.dsi.fastutil.objects.Reference2DoubleMap;
import it.unimi.dsi.fastutil.objects.Reference2DoubleOpenHashMap;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;

public final class TerrainGenerator
{
	private static final int FIRST_NOISE_Y = -8;
	private static final int NOISE_Y_CELLS = 48;
	private static final int CELL_HEIGHT = 8;

	private final BiomeGenerator biomes;
	private final ChunkGenerator cg;
	private final BlockState geology;

	public TerrainGenerator(long seed, BiomeGenerator biomes, ChunkGenerator cg, BlockState geology)
	{
		this.biomes = biomes;
		this.cg = cg;
		this.geology = geology;
	}

	public void buildNoise(ChunkView chunk)
	{
		ChunkPos pos = chunk.getChunkPos();
		double[][] noises = new double[25][NOISE_Y_CELLS + 1];
		sampleNoises(noises, pos.x << 2, pos.z << 2);

		if (chunk instanceof MinecraftChunkView mc)
		{
			buildMinecraftChunk(mc, noises);
		}
		else
		{
			buildGenericChunk(chunk, noises);
		}
	}

	private void buildMinecraftChunk(MinecraftChunkView chunk, double[][] noises)
	{
		Heightmap floor = chunk.chunk().getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
		Heightmap surface = chunk.chunk().getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
		for (int nX = 0; nX < 4; nX++)
		{
			for (int nZ = 0; nZ < 4; nZ++)
			{
				for (int nY = NOISE_Y_CELLS - 1; nY >= 0; nY--)
				{
					LevelChunkSection section = chunk.chunk().getSections()[nY >> 1];

					double x0y0z0 = noises[getNoiseIndex(nX, nZ)][nY];
					double x1y0z0 = noises[getNoiseIndex(nX + 1, nZ)][nY];
					double x0y0z1 = noises[getNoiseIndex(nX, nZ + 1)][nY];
					double x1y0z1 = noises[getNoiseIndex(nX + 1, nZ + 1)][nY];

					double x0y1z0 = noises[getNoiseIndex(nX, nZ)][nY + 1];
					double x1y1z0 = noises[getNoiseIndex(nX + 1, nZ)][nY + 1];
					double x0y1z1 = noises[getNoiseIndex(nX, nZ + 1)][nY + 1];
					double x1y1z1 = noises[getNoiseIndex(nX + 1, nZ + 1)][nY + 1];

					for (int pY = 0; pY < CELL_HEIGHT; pY++)
					{
						double yP = (double)pY / CELL_HEIGHT;
						int rY = (nY + FIRST_NOISE_Y) * CELL_HEIGHT + pY;

						double x0z0 = Mth.lerp(yP, x0y0z0, x0y1z0);
						double x1z0 = Mth.lerp(yP, x1y0z0, x1y1z0);
						double x0z1 = Mth.lerp(yP, x0y0z1, x0y1z1);
						double x1z1 = Mth.lerp(yP, x1y0z1, x1y1z1);

						for (int pX = 0; pX < 4; pX++)
						{
							double xP = pX / 4.0;
							int rX = nX * 4 + pX;

							double z0 = Mth.lerp(xP, x0z0, x1z0);
							double z1 = Mth.lerp(xP, x0z1, x1z1);

							for (int pZ = 0; pZ < 4; pZ++)
							{
								double zP = pZ / 4.0;
								int rZ = nZ * 4 + pZ;

								double noise = Mth.lerp(zP, z0, z1);

								BlockState state = noise > 0 ? geology : Blocks.AIR.defaultBlockState();

								floor.update(rX, rY, rZ, state);
								surface.update(rX, rY, rZ, state);

								section.setBlockState(rX, rY & 15, rZ, state, false);
							}
						}
					}
				}
			}
		}

		//		Heightmap.populateHeightmaps(chunk.chunk(), Set.of(Heightmap.Type.OCEAN_FLOOR_WG, Heightmap.Type.WORLD_SURFACE_WG));
	}

	private void buildGenericChunk(ChunkView chunk, double[][] noises)
	{
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int nX = 0; nX < 4; nX++)
		{
			for (int nZ = 0; nZ < 4; nZ++)
			{
				for (int nY = 0; nY < NOISE_Y_CELLS; nY++)
				{
					double x0y0z0 = noises[getNoiseIndex(nX, nZ)][nY];
					double x1y0z0 = noises[getNoiseIndex(nX + 1, nZ)][nY];
					double x0y0z1 = noises[getNoiseIndex(nX, nZ + 1)][nY];
					double x1y0z1 = noises[getNoiseIndex(nX + 1, nZ + 1)][nY];

					double x0y1z0 = noises[getNoiseIndex(nX, nZ)][nY + 1];
					double x1y1z0 = noises[getNoiseIndex(nX + 1, nZ)][nY + 1];
					double x0y1z1 = noises[getNoiseIndex(nX, nZ + 1)][nY + 1];
					double x1y1z1 = noises[getNoiseIndex(nX + 1, nZ + 1)][nY + 1];

					for (int pY = 0; pY < CELL_HEIGHT; pY++)
					{
						double yP = (double)pY / CELL_HEIGHT;
						int rY = (nY + FIRST_NOISE_Y) * CELL_HEIGHT + pY;

						double x0z0 = Mth.lerp(yP, x0y0z0, x0y1z0);
						double x1z0 = Mth.lerp(yP, x1y0z0, x1y1z0);
						double x0z1 = Mth.lerp(yP, x0y0z1, x0y1z1);
						double x1z1 = Mth.lerp(yP, x1y0z1, x1y1z1);

						for (int pX = 0; pX < 4; pX++)
						{
							double xP = pX / 4.0;
							int rX = nX * 4 + pX;

							double z0 = Mth.lerp(xP, x0z0, x1z0);
							double z1 = Mth.lerp(xP, x0z1, x1z1);

							for (int pZ = 0; pZ < 4; pZ++)
							{
								double zP = pZ / 4.0;
								int rZ = nZ * 4 + pZ;

								double noise = Mth.lerp(zP, z0, z1);

								pos.set(rX, rY, rZ);
								chunk.setBlockState(pos, noise > 0 ? geology : Blocks.AIR.defaultBlockState());
							}
						}
					}
				}
			}
		}
	}

	private static int getNoiseIndex(int x, int z)
	{
		return (x * 5) + z;
	}

	/**
	 * Samples the highest solid block at a biome lattice point, where horizontal interpolation is unnecessary.
	 */
	public static int sampleSurfaceYAtQuart(BiomeGenerator biomes, int x, int z)
	{
		double[] noise = new double[NOISE_Y_CELLS + 1];
		sampleNoise(biomes, noise, x, z);
		for (int cellY = NOISE_Y_CELLS - 1; cellY >= 0; cellY--)
		{
			double lower = noise[cellY];
			double upper = noise[cellY + 1];
			if (lower <= 0 && upper <= 0)
				continue;

			for (int y = CELL_HEIGHT - 1; y >= 0; y--)
				if (Mth.lerp((double)y / CELL_HEIGHT, lower, upper) > 0)
					return (cellY + FIRST_NOISE_Y) * CELL_HEIGHT + y;
		}
		return FIRST_NOISE_Y * CELL_HEIGHT - 1;
	}

	public NoiseColumn sampleBaseColumn(int x, int z)
	{
		int gridX = Math.floorDiv(x, 4);
		int gridZ = Math.floorDiv(z, 4);
		double xProgress = Math.floorMod(x, 4) / 4.0;
		double zProgress = Math.floorMod(z, 4) / 4.0;
		double[] nearLeft = new double[NOISE_Y_CELLS + 1];
		double[] nearRight = new double[NOISE_Y_CELLS + 1];
		double[] farLeft = new double[NOISE_Y_CELLS + 1];
		double[] farRight = new double[NOISE_Y_CELLS + 1];
		sampleNoise(biomes, nearLeft, gridX, gridZ);
		sampleNoise(biomes, nearRight, gridX + 1, gridZ);
		sampleNoise(biomes, farLeft, gridX, gridZ + 1);
		sampleNoise(biomes, farRight, gridX + 1, gridZ + 1);

		var air = Blocks.AIR.defaultBlockState();
		var column = new BlockState[cg.getGenDepth()];
		for (int i = 0; i < column.length; i++)
		{
			int gridY = i / CELL_HEIGHT;
			double yProgress = (double)(i % CELL_HEIGHT) / CELL_HEIGHT;
			double near = Mth.lerp(xProgress, Mth.lerp(yProgress, nearLeft[gridY], nearLeft[gridY + 1]),
					Mth.lerp(yProgress, nearRight[gridY], nearRight[gridY + 1]));
			double far = Mth.lerp(xProgress, Mth.lerp(yProgress, farLeft[gridY], farLeft[gridY + 1]),
					Mth.lerp(yProgress, farRight[gridY], farRight[gridY + 1]));
			column[i] = Mth.lerp(zProgress, near, far) > 0 ? geology : air;
		}
		return new NoiseColumn(cg.getMinY(), column);
	}

	private void sampleNoises(double[][] noises, int x, int z)
	{
		for (int x1 = 0; x1 < 5; x1++)
			for (int z1 = 0; z1 < 5; z1++)
				sampleNoise(biomes, noises[getNoiseIndex(x1, z1)], x + x1, z + z1);
	}

	private static void sampleNoise(BiomeGenerator biomes, double[] noise, int x, int z)
	{
		Reference2DoubleMap<TerrainBuilder> builders = new Reference2DoubleOpenHashMap<>();
		for (int offsetX = -2; offsetX <= 2; offsetX++)
			for (int offsetZ = -2; offsetZ <= 2; offsetZ++)
			{
				TerrainBiome biome = biomes.getBiome(x + offsetX, z + offsetZ);
				builders.mergeDouble(biome.terrain(), 1.0, Double::sum);
			}

		for (var entry : builders.reference2DoubleEntrySet())
		{
			double weight = entry.getDoubleValue() / 25.0;
			for (int i = 0; i < noise.length; i++)
				noise[i] += entry.getKey().build(x, i + FIRST_NOISE_Y, z) * weight;
		}
	}

	public void buildSurface(ChunkView chunk)
	{
		Random random = new Random();
		int cx = chunk.getChunkPos().x;
		int cz = chunk.getChunkPos().z;
		for (int x = 0; x < 16; x++)
		{
			for (int z = 0; z < 16; z++)
			{
				// TODO: biome interpolator class
				TerrainBiome biome = biomes.getBiome(cx * 4 + (x >> 2), cz * 4 + (z >> 2));
				random.setSeed((cx * 16L + x) * 341873128712L + (cz * 16L + z) * 132897987541L);
				int height = chunk.sampleHeightmap(Heightmap.Types.WORLD_SURFACE_WG, x, z);
				biome.surface().build(chunk, cx * 16 + x, cz * 16 + z, height, random, geology, Blocks.WATER.defaultBlockState());
			}
		}
	}

	public void generateDecorations(WorldGenView world, ChunkView chunk)
	{
		TerrainBiome biome = biomes.getBiome(chunk.getChunkPos().x * 4 + 2, chunk.getChunkPos().z * 4 + 2);

		Random random = new Random();
		long popSeed = setPopulationSeed(random, world.getSeed(), chunk.getChunkPos().x, chunk.getChunkPos().z);
		int i = 0;
		for (ConfiguredDecoration decoration : biome.decorations())
		{
			setDecoratorSeed(random, popSeed, 1, ++i);

			decoration.generate(world, this.cg, random, chunk.getChunkPos().getWorldPosition());
		}
	}

	public long setPopulationSeed(Random random, long worldSeed, int blockX, int blockZ)
	{
		random.setSeed(worldSeed);
		long l = random.nextLong() | 1L;
		long m = random.nextLong() | 1L;
		long n = (long)blockX * l + (long)blockZ * m ^ worldSeed;
		random.setSeed(n);
		return n;
	}

	public void setDecoratorSeed(Random random, long populationSeed, int index, int step)
	{
		long l = populationSeed + (long)index + (long)(10000 * step);
		random.setSeed(l);
	}
}
