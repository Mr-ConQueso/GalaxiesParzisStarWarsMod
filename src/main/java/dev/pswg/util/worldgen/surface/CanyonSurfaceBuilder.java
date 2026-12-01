package dev.pswg.util.worldgen.surface;

import dev.pswg.container.GalaxiesBlocks;
import dev.pswg.util.worldgen.world.ChunkView;
import java.util.Random;
import net.minecraft.world.level.block.state.BlockState;

public class CanyonSurfaceBuilder implements SurfaceBuilder
{
	private final TwoStateSurfaceBuilder stone;
	private final TwoStateSurfaceBuilder sand;

	public CanyonSurfaceBuilder()
	{
		this.stone = new TwoStateSurfaceBuilder(GalaxiesBlocks.CANYON.block().get().defaultBlockState(), 3, GalaxiesBlocks.CANYON.block().get().defaultBlockState(), 16);
		this.sand = new TwoStateSurfaceBuilder(GalaxiesBlocks.CANYON_SAND.get().defaultBlockState(), 3, GalaxiesBlocks.CANYON.block().get().defaultBlockState(), 16);
	}

	public static boolean isHighland(int surfaceY)
	{
		return surfaceY > 75;
	}

	@Override
	public void build(ChunkView chunk, int x, int z, int height, Random random, BlockState defaultBlock, BlockState defaultFluid)
	{
		if (isHighland(height))
		{
			stone.build(chunk, x, z, height, random, defaultBlock, defaultFluid);
		}
		else
		{
			sand.build(chunk, x, z, height, random, defaultBlock, defaultFluid);
		}
	}
}
