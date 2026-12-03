package dev.pswg.gadgets.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.pswg.Galaxies;
import dev.pswg.GalaxiesConfig;
import dev.pswg.container.DecorativeContent;
import dev.pswg.vehicles.Ship;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.List;

@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT)
public final class ElectrobinocularView
{
	private static final int TEXTURE_WIDTH = 640;
	private static final int TEXTURE_HEIGHT = 320;
	private static final int BLACK = 0xFF000000;
	private static final ResourceLocation OVERLAY = Galaxies.id("textures/gui/overlay/electrobinoculars.png");
	private static int zoomStep = -1;
	private static float previousScale = 1F;
	private static float scale = 1F;

	@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static final class ModEvents
	{
		@SubscribeEvent
		public static void registerOverlay(RegisterGuiLayersEvent event)
		{
			event.registerBelow(VanillaGuiLayers.CROSSHAIR, Galaxies.id("electrobinoculars"), ElectrobinocularView::renderOverlay);
		}
	}

	private static boolean viewing()
	{
		var client = Minecraft.getInstance();
		var player = client.player;
		return player != null && player.isAlive() && !player.isSpectator() && !player.isSleeping()
				&& client.getCameraEntity() == player && client.options.getCameraType().isFirstPerson()
				&& !(player.getVehicle() instanceof Ship)
				&& player.isUsingItem() && player.getUseItem().is(DecorativeContent.ELECTROBINOCULARS.get());
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event)
	{
		if (!viewing())
		{
			zoomStep = -1;
			previousScale = scale = 1F;
			return;
		}
		previousScale = scale;
		scale = Mth.lerp(0.5F, scale, 1F / magnification());
	}

	@SubscribeEvent
	public static void scroll(InputEvent.MouseScrollingEvent event)
	{
		if (!viewing())
			return;
		double delta = event.getScrollDeltaY();
		if (delta != 0)
		{
			var magnifications = GalaxiesConfig.BINOCULAR_MAGNIFICATIONS.get();
			int steps = (int) Math.round(Mth.clamp(delta, -magnifications.size(), magnifications.size()));
			zoomStep = Mth.clamp(activeStep(magnifications) + (steps == 0 ? (int) Math.signum(delta) : steps), 0, magnifications.size() - 1);
		}
		event.setCanceled(true);
	}

	private static int magnification()
	{
		var magnifications = GalaxiesConfig.BINOCULAR_MAGNIFICATIONS.get();
		return magnifications.get(activeStep(magnifications));
	}

	private static int activeStep(List<Integer> magnifications)
	{
		if (zoomStep >= 0)
			return Math.min(zoomStep, magnifications.size() - 1);
		int target = GalaxiesConfig.BINOCULAR_DEFAULT_MAGNIFICATION.getAsInt();
		int closest = 0;
		for (int step = 1; step < magnifications.size(); step++)
			if (Math.abs(magnifications.get(step) - target) < Math.abs(magnifications.get(closest) - target))
				closest = step;
		return closest;
	}

	public static float projectionScale(float partialTick)
	{
		return viewing() ? Mth.lerp(partialTick, previousScale, scale) : 1F;
	}

	@SubscribeEvent
	public static void fov(ViewportEvent.ComputeFov event)
	{
		if (event.usedConfiguredFov())
			event.setFOV(event.getFOV() * projectionScale((float) event.getPartialTick()));
	}

	@SubscribeEvent
	public static void renderHand(RenderHandEvent event)
	{
		if (viewing())
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void hideOverlappingHud(RenderGuiLayerEvent.Pre event)
	{
		if ((event.getName().equals(VanillaGuiLayers.CROSSHAIR) || event.getName().equals(VanillaGuiLayers.SELECTED_ITEM_NAME))
				&& viewing())
			event.setCanceled(true);
	}

	private static void renderOverlay(GuiGraphics graphics, DeltaTracker delta)
	{
		if (!viewing() || Minecraft.getInstance().options.hideGui)
			return;

		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int lensWidth = Math.min(width * 9 / 10, height * 8 / 5);
		int lensHeight = lensWidth / 2;
		int x = (width - lensWidth) / 2;
		int y = (height - lensHeight) / 2;
		graphics.fill(0, 0, width, y, BLACK);
		graphics.fill(0, y + lensHeight, width, height, BLACK);
		graphics.fill(0, y, x, y + lensHeight, BLACK);
		graphics.fill(x + lensWidth, y, width, y + lensHeight, BLACK);
		graphics.flush();

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		graphics.blit(OVERLAY, x, y, lensWidth, lensHeight, 0F, 0F,
				TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
		RenderSystem.disableBlend();
		graphics.drawCenteredString(Minecraft.getInstance().font, magnification() + "×",
				width / 2, y + lensHeight - 12, 0xD6DB8E);
	}

	private ElectrobinocularView() {}
}
