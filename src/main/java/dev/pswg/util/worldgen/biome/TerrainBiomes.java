package dev.pswg.util.worldgen.biome;

import dev.pswg.Galaxies;
import dev.pswg.container.GalaxiesBlocks;
import dev.pswg.util.worldgen.decoration.ConfiguredDecoration;
import dev.pswg.util.worldgen.decoration.PatchDecoration;
import dev.pswg.util.worldgen.decoration.RockDecoration;
import dev.pswg.util.worldgen.decorator.ChanceHeightmapDecorator;
import dev.pswg.util.worldgen.decorator.CountHeightmapDecorator;
import dev.pswg.util.worldgen.surface.CanyonSurfaceBuilder;
import dev.pswg.util.worldgen.surface.SaltFlatsSurfaceBuilder;
import dev.pswg.util.worldgen.surface.TwoStateSurfaceBuilder;
import dev.pswg.util.worldgen.terrain.*;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

public class TerrainBiomes
{
	public static final ResourceKey<Biome> TATOOINE_CANYON_HIGHLANDS = biomeKey("canyon_highlands");

	public static final TerrainBiome TATOOINE_CRAGGY_DUNES = new TerrainBiome(
			biomeKey("craggy_dunes"),
			new TwoStateSurfaceBuilder(GalaxiesBlocks.DESERT_SAND.get().defaultBlockState(), 3, GalaxiesBlocks.SMOOTH_DESERT_SANDSTONE.get().defaultBlockState(), 16),
			new CraggyDunesTerrainBuilder(),
			List.of(
					ConfiguredDecoration.of(
							new CountHeightmapDecorator(3),
							new PatchDecoration(GalaxiesBlocks.FUNNEL_FLOWER.get().defaultBlockState(), 5, 8, true, List.of(GalaxiesBlocks.DESERT_SAND.get()))
					)
			)
	);

	public static final TerrainBiome TATOOINE_SOFT_DUNES = new TerrainBiome(
			biomeKey("soft_dunes"),
			new TwoStateSurfaceBuilder(GalaxiesBlocks.DESERT_SAND.get().defaultBlockState(), 3, GalaxiesBlocks.SMOOTH_DESERT_SANDSTONE.get().defaultBlockState(), 16),
			new SoftDunesTerrainBuilder(),
			List.of(
					ConfiguredDecoration.of(
							new CountHeightmapDecorator(3),
							new PatchDecoration(GalaxiesBlocks.FUNNEL_FLOWER.get().defaultBlockState(), 5, 8, true, List.of(GalaxiesBlocks.DESERT_SAND.get()))
					)
			)
	);
	public static final TerrainBiome TATOOINE_SALT_FLATS = new TerrainBiome(
			biomeKey("salt_flats"),
			new SaltFlatsSurfaceBuilder(),
			new SaltFlatsTerrainBuilder(),
			List.of(
					ConfiguredDecoration.of(
							new ChanceHeightmapDecorator(18),
							new PatchDecoration(GalaxiesBlocks.HKAK_BUSH.get().defaultBlockState(), 5, 8, true, List.of(GalaxiesBlocks.CAKED_SALT.get(), GalaxiesBlocks.CANYON_SAND.get()))
					),
					ConfiguredDecoration.of(
							new ChanceHeightmapDecorator(12),
							new RockDecoration(GalaxiesBlocks.CAKED_SALT.get().defaultBlockState(), GalaxiesBlocks.CAKED_SALT.get())
					)
			)
	);

	public static final TerrainBiome TATOOINE_DUNE_SEA = new TerrainBiome(
			biomeKey("dunes"),
			new TwoStateSurfaceBuilder(GalaxiesBlocks.DESERT_SAND.get().defaultBlockState(), 3, GalaxiesBlocks.SMOOTH_DESERT_SANDSTONE.get().defaultBlockState(), 16),
			new DunesTerrainBuilder(),
			List.of(
					ConfiguredDecoration.of(
							new ChanceHeightmapDecorator(6),
							new PatchDecoration(GalaxiesBlocks.TUBER_STALK.get().defaultBlockState(), 5, 8, true, List.of(GalaxiesBlocks.DESERT_SAND.get()))
					)
			)
	);

	public static final TerrainBiome TATOOINE_CANYON = new TerrainBiome(
			biomeKey("canyons"),
			new CanyonSurfaceBuilder(),
			new CanyonTerrainBuilder(),
			List.of(
			)
	);

	static
	{
		BiomeList.register(TATOOINE_CRAGGY_DUNES);
		BiomeList.register(TATOOINE_SOFT_DUNES);
		BiomeList.register(TATOOINE_SALT_FLATS);
		BiomeList.register(TATOOINE_DUNE_SEA);
		BiomeList.register(TATOOINE_CANYON);
	}

	public static void init()
	{
		// Calling this method initializes the biome table after block registration.
	}

	private static ResourceKey<Biome> biomeKey(String region)
	{
		return ResourceKey.create(Registries.BIOME, Galaxies.id("tatooine_" + region));
	}
}
