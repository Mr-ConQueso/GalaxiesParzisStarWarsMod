package dev.pswg.vehicles.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.pswg.Galaxies;
import dev.pswg.GalaxiesConfig;
import dev.pswg.rendering.p3d.P3dRenderer;
import dev.pswg.rendering.p3d.P3dResources;
import dev.pswg.vehicles.Ship;
import dev.pswg.vehicles.VehicleNetwork;
import dev.pswg.vehicles.Vehicles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT)
public final class VehicleClient
{
	private static final KeyMapping ROLL = new KeyMapping("key.pswg.ship_roll", InputConstants.Type.KEYSYM,
			InputConstants.KEY_C, "category.pswg.keybinds");
	private static final List<RenderType> A_WING_LAYERS = Stream.concat(Stream.of(""), Vehicles.Kind.A_WING.liveries.stream())
			.map(livery -> RenderType.entityTranslucent(texture(Vehicles.Kind.A_WING, livery))).toList();
	private static float yaw;
	private static float pitch;
	private static Ship steeredXWing;
	private static Quaternionf xWingRotation;
	private static boolean rotationChanged;
	private static final XWingChaseCamera X_WING_CAMERA = new XWingChaseCamera();
	private static Ship cameraShip;
	private static boolean cameraFront;
	private static Vec3 previousChaseOffset = Vec3.ZERO;
	private static Vec3 chaseOffset = Vec3.ZERO;
	private static final Map<Ship, EngineSound> ENGINES = new HashMap<>();

	private VehicleClient() {}

	@EventBusSubscriber(modid = Galaxies.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static final class ModEvents
	{
		@SubscribeEvent
		public static void keys(RegisterKeyMappingsEvent event) { event.register(ROLL); }

		@SubscribeEvent
		public static void itemModels(FMLClientSetupEvent event)
		{
			event.enqueueWork(() -> {
				for (var kind : Vehicles.Kind.values())
					if (!kind.liveries.isEmpty())
						ItemProperties.register(Vehicles.spawner(kind).get(), Galaxies.id("vehicle_livery"),
								(stack, level, entity, seed) -> (kind.liveries.indexOf(stack.getOrDefault(Vehicles.LIVERY.get(), "")) + 1) / 16F);
			});
		}

		@SubscribeEvent
		public static void buffers(RegisterRenderBuffersEvent event) { A_WING_LAYERS.forEach(event::registerRenderBuffer); }

		@SubscribeEvent
		public static void renderer(EntityRenderersEvent.RegisterRenderers event)
		{
			for (var kind : Vehicles.Kind.values())
				event.registerEntityRenderer(Vehicles.type(kind), context -> new ShipRenderer(context, kind));
		}
	}

	@SubscribeEvent
	public static void finishAwingRender(RenderLevelStageEvent event)
	{
		// Blend the canopy over the pilot and other opaque geometry.
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
			A_WING_LAYERS.forEach(Minecraft.getInstance().renderBuffers().bufferSource()::endBatch);
	}

	public static boolean collectMouse(double horizontal, double vertical)
	{
		var player = Minecraft.getInstance().player;
		if (player == null || !(player.getVehicle() instanceof Ship ship) || !ship.kind().flying()
				|| ship.kind() == Vehicles.Kind.X_WING || ship.pilot() != player)
			return false;
		yaw += (float) (-horizontal * 0.1);
		pitch += (float) (-vertical * 0.1);
		return true;
	}

	public static boolean steerXWing(LocalPlayer player, double horizontal, double vertical)
	{
		var ship = mountedXWing(player);
		if (ship == null)
			return false;
		if (player.hasPermissions(GalaxiesConfig.VEHICLE_PERMISSION_LEVEL.getAsInt()))
		{
			if (steeredXWing != ship)
			{
				clearXWingSteering();
				steeredXWing = ship;
				xWingRotation = ship.trackedOrientation();
			}
			boolean roll = ROLL.isDown() != GalaxiesConfig.SHIP_ROLL_PRIORITY.isTrue();
			var next = Ship.steer(new Quaternionf(xWingRotation), -(float) horizontal * 0.1F, -(float) vertical * 0.1F, roll);
			if (!xWingRotation.equals(next))
			{
				xWingRotation = next;
				ship.setPilotViewRotation(next);
				rotationChanged = true;
			}
		}
		return true;
	}

	private static Ship mountedXWing(Entity rider)
	{
		return rider != null && rider.getVehicle() instanceof Ship ship && ship.kind() == Vehicles.Kind.X_WING
				&& ship.pilot() == rider ? ship : null;
	}

	private static void clearXWingSteering()
	{
		if (steeredXWing != null)
			steeredXWing.setPilotViewRotation(null);
		steeredXWing = null;
		xWingRotation = null;
		rotationChanged = false;
	}

	@SubscribeEvent
	public static void renderHand(RenderHandEvent event)
	{
		if (mountedXWing(Minecraft.getInstance().getCameraEntity()) != null)
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void renderPilot(RenderPlayerEvent.Pre event)
	{
		var client = Minecraft.getInstance();
		if (client.screen == null && event.getEntity() == client.getCameraEntity() && mountedXWing(event.getEntity()) != null)
			event.setCanceled(true);
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void attack(InputEvent.InteractionKeyMappingTriggered event)
	{
		var player = Minecraft.getInstance().player;
		if (event.isAttack() && player != null && player.getVehicle() instanceof Ship ship && ship.kind().armed() && ship.pilot() == player)
		{
			event.setSwingHand(false);
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event)
	{
		var client = Minecraft.getInstance();
		var player = client.player;
		if (steeredXWing != null && (mountedXWing(player) != steeredXWing
				|| !player.hasPermissions(GalaxiesConfig.VEHICLE_PERMISSION_LEVEL.getAsInt())))
			clearXWingSteering();
		if (rotationChanged)
		{
			PacketDistributor.sendToServer(new VehicleNetwork.Rotation(steeredXWing.getId(), xWingRotation));
			rotationChanged = false;
		}
		if (player != null && player.getVehicle() instanceof Ship ship && ship.pilot() == player)
		{
			int bits = 0;
			if (client.screen == null)
			{
				var options = client.options;
				if (options.keyUp.isDown()) bits |= VehicleNetwork.FORWARD;
				if (options.keyDown.isDown()) bits |= VehicleNetwork.BACK;
				if (options.keyRight.isDown()) bits |= VehicleNetwork.RIGHT;
				if (options.keyLeft.isDown()) bits |= VehicleNetwork.LEFT;
				if (options.keyAttack.isDown()) bits |= VehicleNetwork.FIRE;
				if (ROLL.isDown() != GalaxiesConfig.SHIP_ROLL_PRIORITY.isTrue()) bits |= VehicleNetwork.ROLL;
			}
			PacketDistributor.sendToServer(new VehicleNetwork.Control(ship.getId(), bits, yaw, pitch));
		}
		yaw = pitch = 0;
		X_WING_CAMERA.tick(mountedXWing(client.getCameraEntity()), client.options.getCameraType());
		tickChaseCamera(client);
		ENGINES.values().removeIf(EngineSound::isStopped);
		if (client.level != null && player != null)
			for (var entity : client.level.entitiesForRendering())
				if (entity instanceof Ship ship && ship.kind() == Vehicles.Kind.X_WING && ship.throttle() > 0.05F && !ENGINES.containsKey(ship)
						&& ship.distanceToSqr(player) < 4096)
				{
					var sound = new EngineSound(ship);
					ENGINES.put(ship, sound);
					client.getSoundManager().play(sound);
				}
	}

	private static void tickChaseCamera(Minecraft client)
	{
		var perspective = client.options.getCameraType();
		if (perspective.isFirstPerson() || client.getCameraEntity() == null
				|| !(client.getCameraEntity().getVehicle() instanceof Ship ship) || !ship.kind().flying()
				|| ship.kind() == Vehicles.Kind.X_WING)
		{
			cameraShip = null;
			return;
		}
		boolean front = perspective.isMirrored();
		var target = chaseTarget(ship, front, 1F);
		if (ship != cameraShip || front != cameraFront)
			previousChaseOffset = chaseOffset = target;
		else
		{
			previousChaseOffset = chaseOffset;
			chaseOffset = chaseOffset.lerp(target, GalaxiesConfig.SHIP_CAMERA_STIFFNESS.getAsDouble());
		}
		cameraShip = ship;
		cameraFront = front;
	}

	public static Vec3 chaseOffset(Ship ship, boolean front, float partial)
	{
		return ship == cameraShip && front == cameraFront ? previousChaseOffset.lerp(chaseOffset, partial)
				: chaseTarget(ship, front, partial);
	}

	public static Vec3 xWingCameraPosition(Ship ship, float partial)
	{
		return X_WING_CAMERA.position(ship, partial);
	}

	private static Vec3 chaseTarget(Ship ship, boolean front, float partial)
	{
		float distance = (float) (9 * GalaxiesConfig.SHIP_CAMERA_BASE_DISTANCE.getAsDouble()
				+ 3 * ship.throttle() * GalaxiesConfig.SHIP_CAMERA_SPEED_DISTANCE.getAsDouble());
		return new Vec3(ship.orientation(partial).transform(new Vector3f(0, 0, front ? -distance : distance)));
	}

	public static View view(Ship ship, float partial)
	{
		var rotation = ship.orientation(partial);
		var forward = rotation.transform(new Vector3f(0, 0, -1));
		var up = rotation.transform(new Vector3f(0, 1, 0));
		float yaw = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
		float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(forward.y, -1, 1)));
		var levelUp = Vec3.directionFromRotation(pitch - 90, yaw);
		var direction = new Vec3(forward);
		var shipUp = new Vec3(up);
		float roll = (float) Math.toDegrees(Math.atan2(direction.dot(levelUp.cross(shipUp)), levelUp.dot(shipUp)));
		return new View(yaw, pitch, roll);
	}

	public record View(float yaw, float pitch, float roll) {}

	private static ResourceLocation texture(Vehicles.Kind kind, String livery)
	{
		String path = livery.isEmpty() ? kind.id : kind.id + "/" + livery;
		return Galaxies.id("textures/ship/" + path + ".png");
	}

	private static final class ShipRenderer extends EntityRenderer<Ship>
	{
		private final Vehicles.Kind kind;

		private ShipRenderer(EntityRendererProvider.Context context, Vehicles.Kind kind)
		{
			super(context);
			this.kind = kind;
		}

		@Override
		public boolean shouldRender(Ship ship, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z)
		{
			var client = Minecraft.getInstance();
			if (kind == Vehicles.Kind.X_WING && client.options.getCameraType().isFirstPerson() && mountedXWing(client.getCameraEntity()) == ship)
				return false;
			return ship.shouldRender(x, y, z) && frustum.isVisible(ship.getBoundingBox().inflate(kind.flying() ? 6 : 2));
		}

		@Override
		public void render(Ship ship, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light)
		{
			var asset = P3dResources.MODELS.get(ship.model());
			if (asset != null)
			{
				pose.pushPose();
				pose.translate(0, ship.modelHeight(), 0);
				pose.mulPose(ship.orientation(partial));
				var texture = getTextureLocation(ship);
				if (kind == Vehicles.Kind.A_WING)
					P3dRenderer.render(asset, pose, buffers.getBuffer(RenderType.entityTranslucent(texture)),
							part -> ship.partTransform(part, partial), light, OverlayTexture.NO_OVERLAY);
				else
					P3dRenderer.render(asset, pose, buffers, part -> texture, part -> ship.partTransform(part, partial), light, OverlayTexture.NO_OVERLAY);
				pose.popPose();
			}
		}

		@Override
		public ResourceLocation getTextureLocation(Ship ship) { return texture(kind, ship.livery()); }
	}

	private static final class EngineSound extends AbstractTickableSoundInstance
	{
		private final Ship ship;

		private EngineSound(Ship ship)
		{
			super(Vehicles.ENGINE.get(), SoundSource.NEUTRAL, ship.getRandom());
			this.ship = ship;
			this.looping = true;
			tick();
		}

		@Override
		public void tick()
		{
			if (ship.isRemoved() || ship.level() != Minecraft.getInstance().level || ship.throttle() <= 0.05F)
			{
				stop();
				return;
			}
			x = ship.getX();
			y = ship.getY();
			z = ship.getZ();
			volume = 0.2F + 0.3F * ship.throttle();
			pitch = 0.65F + ship.throttle() * 0.2F;
		}
	}
}
