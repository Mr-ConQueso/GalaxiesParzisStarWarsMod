package dev.pswg;

import com.mojang.logging.LogUtils;
import dev.pswg.blasters.BlasterDefinitions;
import dev.pswg.blasters.Blasters;
import dev.pswg.blasters.BlasterWorkbench;
import dev.pswg.command.DimensionCommand;
import dev.pswg.container.ArmorContent;
import dev.pswg.container.CoreComponents;
import dev.pswg.container.CoreSounds;
import dev.pswg.container.Crates;
import dev.pswg.container.DecorativeContent;
import dev.pswg.particle.GalaxiesParticles;
import dev.pswg.container.DrinkItems;
import dev.pswg.container.GalaxiesBlocks;
import dev.pswg.container.GalaxiesItems;
import dev.pswg.container.LegacyConstruction;
import dev.pswg.container.Tatooine;
import dev.pswg.datagen.G3dData;
import dev.pswg.datagen.TerrainData;
import dev.pswg.gadgets.Demolitions;
import dev.pswg.gadgets.Workstations;
import dev.pswg.gadgets.signals.SignalGadgets;
import dev.pswg.model.g3d.G3dResources;
import dev.pswg.plate.Plates;
import dev.pswg.rendering.p3d.P3dResources;
import dev.pswg.structure.DerelictContainer;
import dev.pswg.sabers.Sabers;
import dev.pswg.vehicles.Vehicles;
import dev.pswg.jetpacks.Jetpacks;
import dev.pswg.species.Species;
import dev.pswg.species.SpeciesItems;
import dev.pswg.mobs.Creatures;
import dev.pswg.utilities.LegacyUtilities;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

@Mod(Galaxies.MODID)
public final class Galaxies
{
	public static final String MODID = "pswg";
	public static final Logger LOGGER = LogUtils.getLogger();

	public Galaxies(IEventBus modBus, ModContainer container)
	{
		GalaxiesConfig.register(container);
		NeoForge.EVENT_BUS.addListener(Galaxies::registerReloadListeners);
		NeoForge.EVENT_BUS.addListener(DimensionCommand::register);
		GalaxiesBlocks.register(modBus);
		LegacyConstruction.register(modBus);
		DecorativeContent.register(modBus);
		CoreComponents.register(modBus);
		CoreSounds.register(modBus);
		GalaxiesParticles.register(modBus);
		GalaxiesItems.register(modBus);
		ArmorContent.register(modBus);
		Blasters.register(modBus);
		BlasterWorkbench.register(modBus);
		Sabers.register(modBus);
		Vehicles.register(modBus);
		Jetpacks.register(modBus);
		Species.register(modBus);
		SpeciesItems.register(modBus);
		Creatures.register(modBus);
		LegacyUtilities.register(modBus);
		Demolitions.register(modBus);
		Workstations.register(modBus);
		SignalGadgets.register(modBus);
		DerelictContainer.register(modBus);
		Crates.register(modBus);
		DrinkItems.register(modBus);
		Plates.register(modBus);
		modBus.addListener(TerrainData::gather);
		modBus.addListener(G3dData::gather);
		modBus.addListener(Tatooine::register);
	}

	public static ResourceLocation id(String path)
	{
		return ResourceLocation.fromNamespaceAndPath(MODID, path);
	}

	private static void registerReloadListeners(AddReloadListenerEvent event)
	{
		event.addListener(G3dResources.SERVER);
		event.addListener(P3dResources.RIGS);
		event.addListener(BlasterDefinitions.SERVER);
	}
}
