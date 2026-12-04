package dev.pswg.gadgets.signals.client;

import com.mojang.math.Axis;
import dev.pswg.Galaxies;
import dev.pswg.gadgets.signals.Radio;
import dev.pswg.gadgets.signals.SignalGadgets;
import dev.pswg.gadgets.signals.SignalNetwork;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.Optional;

@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT)
public final class SignalClient
{
	private static final ResourceLocation FOB_SPRITE = Galaxies.id("textures/gui/signals/tracking_fob.png");
	private static final ResourceLocation FOB_ANIMATION = Galaxies.id("textures/gui/signals/tracking_fob_animated.png");
	private static final ResourceLocation FOB_OVERLAY = Galaxies.id("textures/gui/signals/tracking_fob_overlay.png");
	private static SignalNetwork.Waypoints waypoints = new SignalNetwork.Waypoints(Optional.empty(), Optional.empty());
	private static SignalNetwork.Pulse pulse;
	private static int pulseAge = 8;
	private static int beepInterval;
	private static int beep;

	private SignalClient() {}

	@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static final class ModEvents
	{
		@SubscribeEvent
		public static void screen(RegisterMenuScreensEvent event)
		{
			event.register(SignalGadgets.MENU.get(), SignalScreen::new);
			SignalNetwork.client(update -> {
				if (Minecraft.getInstance().screen instanceof SignalScreen screen && screen.getMenu().containerId == update.menu())
					screen.contacts(update);
			}, update -> waypoints = update, update -> {
				pulse = update;
				pulseAge = 0;
			});
		}

		@SubscribeEvent
		public static void hud(RegisterGuiLayersEvent event)
		{
			event.registerAbove(VanillaGuiLayers.CROSSHAIR, Galaxies.id("handheld_signals"), SignalClient::render);
		}
	}

	@SubscribeEvent
	public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event)
	{
		waypoints = new SignalNetwork.Waypoints(Optional.empty(), Optional.empty());
		pulse = null;
		beep = 0;
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event)
	{
		var client = Minecraft.getInstance();
		if (!tracking(client))
		{
			pulse = null;
			beep = 0;
			return;
		}
		if (pulseAge < 8)
			pulseAge++;
		if (!hasSignal())
		{
			beep = 0;
			return;
		}
		if (beep > 0)
			beep--;
		if (beep == 0)
		{
			beepInterval = switch (pulse.proximity())
			{
				case 3 -> 5;
				case 2 -> 9;
				case 1 -> 15;
				default -> 24;
			};
			beep = beepInterval;
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), 1.3F, 0.18F));
		}
	}

	private static boolean tracking(Minecraft client)
	{
		return client.player != null && client.player.isAlive() && client.player.isUsingItem()
				&& client.player.getUseItem().is(SignalGadgets.FOB.get());
	}

	private static boolean hasSignal() { return pulse != null && pulseAge < 8 && pulse.proximity() >= 0; }

	private static void render(GuiGraphics graphics, DeltaTracker delta)
	{
		var client = Minecraft.getInstance();
		var player = client.player;
		if (player == null || !player.isAlive() || client.options.hideGui || client.screen != null || client.getCameraEntity() != player)
			return;
		int center = graphics.guiWidth() / 2;
		if (tracking(client))
		{
			int y = graphics.guiHeight() / 2 + 23;
			if (hasSignal())
			{
				// The strip starts with the lit frame, followed by two idle frames.
				int frame = beep == 0 ? 2 : Math.min(beepInterval - beep, 2);
				graphics.blit(FOB_ANIMATION, center - 13, y, 0, frame * 16, 16, 16, 16, 48);
				if (frame == 0)
					graphics.blit(FOB_OVERLAY, center - 13, y, 0, 0, 16, 16, 16, 16);
				arrow(graphics, center + 12, y + 8, pulse.bearing() * 22.5F - player.getYRot());
				var band = Component.translatable("hud.pswg.signals.band." + pulse.proximity());
				var text = pulse.elevation() == 0 ? band : Component.translatable(
						pulse.elevation() > 0 ? "hud.pswg.signals.above" : "hud.pswg.signals.below", band);
				graphics.drawCenteredString(client.font, text, center, y + 20, 0xFFBDE4EC);
			}
			else
			{
				graphics.blit(FOB_SPRITE, center - 8, y, 0, 0, 16, 16, 16, 16);
				graphics.drawCenteredString(client.font, Component.translatable(
						player.getUseItem().has(SignalGadgets.BINDING.get()) ? "hud.pswg.signals.no_signal" : "tooltip.pswg.signals.unbound"),
						center, y + 20, 0xFFBDE4EC);
			}
		}

		if (!Radio.carriesCommlink(player))
			return;
		waypoints.personal().ifPresent(point -> waypoint(graphics, client, point, Component.translatable("hud.pswg.signals.personal"), 15));
		waypoints.received().ifPresent(ping -> waypoint(graphics, client, ping.position(),
				Component.translatable("hud.pswg.signals.from", ping.sender()), 30));
	}

	private static void waypoint(GuiGraphics graphics, Minecraft client, GlobalPos point, Component label, int y)
	{
		var player = client.player;
		if (!point.dimension().equals(player.level().dimension()))
			return;
		var offset = Vec3.atCenterOf(point.pos()).subtract(player.position());
		float relative = (float) Math.toDegrees(Mth.atan2(-offset.x, offset.z)) - player.getYRot();
		arrow(graphics, 13, y + 4, relative);
		var text = Component.translatable("hud.pswg.signals.waypoint", label, Math.round(offset.length()));
		graphics.drawString(client.font, text, 25, y, 0xFFBDE4EC);
	}

	private static void arrow(GuiGraphics graphics, int x, int y, float bearing)
	{
		var pose = graphics.pose();
		pose.pushPose();
		pose.translate(x, y, 0);
		pose.mulPose(Axis.ZP.rotationDegrees(bearing));
		graphics.fill(-1, -6, 1, 5, 0xFFBDE4EC);
		graphics.fill(-2, -5, 2, -4, 0xFFBDE4EC);
		graphics.fill(-3, -4, 3, -2, 0xFFBDE4EC);
		pose.popPose();
	}
}
