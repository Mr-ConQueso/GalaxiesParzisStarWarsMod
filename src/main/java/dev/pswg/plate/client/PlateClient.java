package dev.pswg.plate.client;

import dev.pswg.Galaxies;
import dev.pswg.plate.Plates;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = Galaxies.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlateClient
{
	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
	{
		event.registerBlockEntityRenderer(Plates.ENTITY.get(), context -> new PlateRenderer.Placed());
	}

	@SubscribeEvent
	public static void registerItemRenderer(RegisterClientExtensionsEvent event)
	{
		event.registerItem(new IClientItemExtensions()
		{
			private PlateRenderer renderer;

			@Override
			public BlockEntityWithoutLevelRenderer getCustomRenderer()
			{
				if (renderer == null)
					renderer = new PlateRenderer(Minecraft.getInstance());
				return renderer;
			}
		}, Plates.ITEM.get(), Plates.BLOCK_ITEM.get());
	}

	private PlateClient()
	{
	}
}
