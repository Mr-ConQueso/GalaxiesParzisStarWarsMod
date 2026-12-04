package dev.pswg.vehicles.client;

import dev.pswg.GalaxiesConfig;
import dev.pswg.vehicles.Ship;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class XWingChaseCamera
{
	private Ship ship;
	private Vec3 previousPosition = Vec3.ZERO;
	private Vec3 position = Vec3.ZERO;

	void tick(Ship ship, CameraType perspective)
	{
		if (ship == null)
		{
			this.ship = null;
			return;
		}

		var center = ship.position();
		if (ship != this.ship)
		{
			this.ship = ship;
			position = center;
		}

		previousPosition = position;
		float distance = 0;
		if (!perspective.isFirstPerson())
		{
			distance = (float) (13 * GalaxiesConfig.SHIP_CAMERA_BASE_DISTANCE.getAsDouble()
					+ 3 * GalaxiesConfig.SHIP_CAMERA_SPEED_DISTANCE.getAsDouble() * ship.throttle());
			if (perspective.isMirrored())
				distance = -distance;
		}
		var offset = new Vec3(ship.orientation(1F).transform(new Vector3f(0, 0, distance)));
		var target = position.lerp(center.add(offset), GalaxiesConfig.SHIP_CAMERA_STIFFNESS.getAsDouble());
		position = clipToTerrain(ship, center, target);
	}

	Vec3 position(Ship ship, float partial)
	{
		return ship == this.ship ? previousPosition.lerp(position, partial) : ship.getPosition(partial);
	}

	private static Vec3 clipToTerrain(Ship ship, Vec3 center, Vec3 target)
	{
		double distance = center.distanceTo(target);
		if (distance < 1E-6)
			return target;
		double clearDistance = distance;
		for (int i = 0; i < 8; i++)
		{
			var corner = new Vec3((i & 1) == 0 ? -0.1 : 0.1, (i & 2) == 0 ? -0.1 : 0.1, (i & 4) == 0 ? -0.1 : 0.1);
			var hit = ship.level().clip(new ClipContext(center.add(corner), target.add(corner), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, ship));
			if (hit.getType() != HitResult.Type.MISS)
				clearDistance = Math.min(clearDistance, center.distanceTo(hit.getLocation()));
		}
		return center.lerp(target, clearDistance / distance);
	}
}
