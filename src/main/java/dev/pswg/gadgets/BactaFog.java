package dev.pswg.gadgets;

import dev.pswg.GalaxiesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

final class BactaFog
{
	private static final double STEP = 1.05;
	private static final double HEIGHT = 0.75;

	static void release(ServerLevel level, Vec3 position)
	{
		level.playSound(null, position.x, position.y, position.z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.BLOCKS, 0.75F, 0.8F);
		var ground = floor(level, position.add(0, 0.15, 0), level.getMinBuildHeight());
		if (ground == null)
			return;
		var cloud = Demolitions.BACTA_CLOUD.get().create(level);
		if (cloud != null)
		{
			cloud.setPos(ground);
			level.addFreshEntity(cloud);
		}
	}

	static Map<BlockPos, SmokeCloud.VisualCell> spread(ServerLevel level, Vec3 center)
	{
		int radius = GalaxiesConfig.BACTA_FOG_RADIUS.getAsInt();
		var origin = floor(level, center.add(0, 0.1, 0), center.y - STEP);
		if (origin == null)
			return Map.of();

		var start = BlockPos.containing(origin);
		var visited = new HashSet<ColumnPos>();
		visited.add(new ColumnPos(start.getX(), start.getZ()));
		var pending = new ArrayDeque<Vec3>();
		pending.add(origin);
		var cells = new HashMap<BlockPos, SmokeCloud.VisualCell>();
		while (!pending.isEmpty())
		{
			var ground = pending.removeFirst();
			var pos = BlockPos.containing(ground);
			int dx = pos.getX() - start.getX();
			int dz = pos.getZ() - start.getZ();
			int density = dx * dx + dz * dz <= 4 ? 5 : 3;
			cells.put(pos, new SmokeCloud.VisualCell(density, (float) (ground.y - pos.getY())));

			for (var direction : Direction.Plane.HORIZONTAL)
			{
				var neighbor = pos.relative(direction);
				int x = neighbor.getX() - start.getX();
				int z = neighbor.getZ() - start.getZ();
				var column = new ColumnPos(neighbor.getX(), neighbor.getZ());
				if (x * x + z * z > radius * radius || visited.contains(column) || !level.hasChunkAt(neighbor))
					continue;
				var next = floor(level, new Vec3(neighbor.getX() + 0.5, ground.y + 0.1, neighbor.getZ() + 0.5), ground.y - STEP);
				if (next == null)
					next = floor(level, new Vec3(neighbor.getX() + 0.5, ground.y + STEP, neighbor.getZ() + 0.5), ground.y + 0.1);
				if (next == null || Math.abs(next.y - origin.y) > radius)
					continue;
				double clearance = Math.max(ground.y, next.y) + 0.1;
				if (trace(level, new Vec3(ground.x, clearance, ground.z), new Vec3(next.x, clearance, next.z)).getType() != HitResult.Type.MISS)
					continue;
				visited.add(column);
				pending.addLast(next);
			}
		}
		return Map.copyOf(cells);
	}

	static void heal(ServerLevel level, Vec3 center, Map<BlockPos, SmokeCloud.VisualCell> cells)
	{
		float healing = GalaxiesConfig.BACTA_HEAL_PER_SECOND.get().floatValue();
		if (healing == 0)
			return;
		var bounds = new AABB(BlockPos.containing(center)).inflate(GalaxiesConfig.BACTA_FOG_RADIUS.getAsInt() + 1);
		for (var entity : level.getEntitiesOfClass(LivingEntity.class, bounds,
				target -> target.isAlive() && !target.isSpectator() && target.getHealth() < target.getMaxHealth()))
		{
			var feet = entity.blockPosition();
			if (inFog(feet, entity.getY(), cells) || inFog(feet.below(), entity.getY(), cells))
				entity.heal(healing);
		}
	}

	private static boolean inFog(BlockPos pos, double feetY, Map<BlockPos, SmokeCloud.VisualCell> cells)
	{
		var cell = cells.get(pos);
		if (cell == null)
			return false;
		double height = feetY - (pos.getY() + cell.floorOffset());
		return height >= -0.01 && height <= HEIGHT;
	}

	@Nullable
	private static Vec3 floor(ServerLevel level, Vec3 from, double bottom)
	{
		var hit = trace(level, from, new Vec3(from.x, bottom, from.z));
		return hit.getType() == HitResult.Type.BLOCK && hit.getDirection() == Direction.UP && !hit.isInside()
				? hit.getLocation() : null;
	}

	private static BlockHitResult trace(ServerLevel level, Vec3 from, Vec3 to)
	{
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
	}

	private BactaFog() {}
}
