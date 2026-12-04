package dev.pswg.mixin.client;

import dev.pswg.vehicles.Ship;
import dev.pswg.vehicles.Vehicles;
import dev.pswg.vehicles.client.VehicleClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class VehicleCameraMixin
{
	@Shadow protected abstract void setRotation(float yaw, float pitch, float roll);
	@Shadow protected abstract void setPosition(double x, double y, double z);
	@Shadow protected abstract void move(float back, float up, float side);
	@Shadow public abstract Vec3 getPosition();
	@Shadow @Final private Quaternionf rotation;
	@Shadow @Final private Vector3f forwards;
	@Shadow @Final private Vector3f up;
	@Shadow @Final private Vector3f left;

	@Inject(method = "setup", at = @At("TAIL"))
	private void pswg$camera(BlockGetter level, Entity entity, boolean detached, boolean front, float partial, CallbackInfo ci)
	{
		if (!(entity.getVehicle() instanceof Ship ship) || !ship.kind().flying())
			return;
		var view = VehicleClient.view(ship, partial);
		if (front)
			setRotation(view.yaw() + 180, -view.pitch(), -view.roll());
		else
			setRotation(view.yaw(), view.pitch(), view.roll());
		if (ship.kind() == Vehicles.Kind.X_WING)
		{
			// Preserve the full bank through vertical and inverted flight.
			rotation.set(ship.orientation(partial));
			if (front)
				rotation.rotateY((float) Math.PI);
			rotation.transform(forwards.set(0, 0, -1));
			rotation.transform(up.set(0, 1, 0));
			rotation.transform(left.set(-1, 0, 0));
			var position = detached ? VehicleClient.xWingCameraPosition(ship, partial)
					: ship.getPosition(partial).add(new Vec3(up).scale(0.1));
			setPosition(position.x, position.y, position.z);
			return;
		}

		var cockpit = ship.kind() == Vehicles.Kind.A_WING
				? ship.pilotPosition(partial, entity.getEyeHeight()) : entity.getEyePosition(partial);
		if (ship.kind() == Vehicles.Kind.TIE_LN && !detached)
			// The archive has an opaque cockpit exterior. Put the eye just ahead of the viewport.
			cockpit = ship.pilotPosition(partial, entity.getEyeHeight())
					.add(new Vec3(ship.orientation(partial).transform(new Vector3f(0, 0, -0.98F))));
		setPosition(cockpit.x, cockpit.y, cockpit.z);
		if (detached)
		{
			move(0, 1.5F, 0);
			var start = getPosition();
			var offset = VehicleClient.chaseOffset(ship, front, partial);
			double clearance = 1;
			for (int i = 0; i < 8; i++)
			{
				var corner = start.add((i & 1) == 0 ? -0.1 : 0.1, (i & 2) == 0 ? -0.1 : 0.1, (i & 4) == 0 ? -0.1 : 0.1);
				var hit = level.clip(new ClipContext(corner, corner.add(offset), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
				if (hit.getType() != HitResult.Type.MISS && offset.lengthSqr() > 0)
					clearance = Math.min(clearance, hit.getLocation().distanceTo(corner) / offset.length());
			}
			var end = start.add(offset.scale(clearance));
			setPosition(end.x, end.y, end.z);
		}
	}
}
