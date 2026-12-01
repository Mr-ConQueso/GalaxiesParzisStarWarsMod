package dev.pswg.blasters.client;

import dev.pswg.blasters.BlasterItem;
import dev.pswg.blasters.Blasters;
import dev.pswg.rendering.p3d.P3dResources;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class LegacyBlasterPose
{
	private static final float WRIST_REACH = 8.8F / 16F;

	public static void apply(PlayerModel<?> model, LivingEntity entity, float limbAngle, float limbDistance, float age)
	{
		if (!(entity instanceof Player player) || player.isSwimming())
			return;
		model.head.zRot = 0;
		if (player == BlasterSight.firstPersonPlayer())
			return;
		var main = player.getMainHandItem();
		var off = player.getOffhandItem();
		var mainDefinition = BlasterItem.definition(player.level(), main);
		var offDefinition = BlasterItem.definition(player.level(), off);
		var mainLegacy = mainDefinition == null ? null : mainDefinition.legacy().orElse(null);
		var offLegacy = offDefinition == null ? null : offDefinition.legacy().orElse(null);
		if (mainLegacy == null && offLegacy == null)
			return;

		boolean patrol = player.getData(Blasters.PATROL);
		if (mainLegacy != null && offLegacy != null)
		{
			if (mainLegacy.oneHanded() && offLegacy.oneHanded())
				dual(model, player, limbAngle, limbDistance, age, patrol);
			return;
		}
		boolean mainHand = mainLegacy != null;
		boolean left = (player.getMainArm() == HumanoidArm.LEFT) == mainHand;
		var primary = left ? model.leftArm : model.rightArm;
		var support = left ? model.rightArm : model.leftArm;
		var primaryArm = left ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
		var stack = mainHand ? main : off;
		var legacy = mainHand ? mainLegacy : offLegacy;
		var definition = mainHand ? mainDefinition : offDefinition;
		int side = left ? -1 : 1;
		boolean ads = BlasterItem.state(stack).isAiming();
		boolean keepOtherArm = definition.reload().isPresent() && !(mainHand ? off : main).isEmpty();
		var id = stack.get(Blasters.ID.get());
		var mesh = id == null ? null : P3dResources.MODELS.get(id.withPrefix("item/blaster/"));
		if (!legacy.oneHanded() && mesh != null)
		{
			var grip = twoHandedGrip(model, player, primaryArm, stack, mesh.transform("support_grip"));
			if (grip != null)
			{
				pointArmAt(primary, grip.primary());
				pointArmAt(support, grip.support());
				if (ads)
					model.head.zRot = -side * 0.2F;
				return;
			}
		}

		float bounce = limbDistance * Mth.sin(limbAngle / 2F) * 0.05F;
		if (legacy.oneHanded())
		{
			if (!patrol)
			{
				primary.xRot = (ads ? -1.6F : -1.35F) + model.head.xRot - side * bounce;
				primary.yRot = model.head.yRot - side * 0.1F;
				if (ads && !keepOtherArm)
				{
					support.xRot = -1.5F + model.head.xRot + side * bounce;
					support.yRot = model.head.yRot + side * 0.5F;
				}
			}
			float blend = patrol ? 1F : walkBlend(limbDistance);
			lerp(primary, blend, -1.436F + bounce, -side * 0.808F, side * 0.269F);
			if (!keepOtherArm)
				lerp(support, blend, -1.077F - bounce, 0, side * 0.539F);
		}
		else if (patrol)
		{
			float leftBreath = Mth.sin(age / 15F + entity.getId()) * 0.01F;
			float rightBreath = Mth.cos(age / 15F - entity.getId()) * 0.01F;
			if (!keepOtherArm)
				lerp(support, 1, -0.539F - bounce + (left ? rightBreath : leftBreath), -side * 0.269F, side * 0.09F);
			lerp(primary, 1, -0.808F + bounce + (left ? leftBreath : rightBreath), -side * 1.077F, 0);
		}
		else
		{
			float aim = ads ? 0.4F : 0;
			primary.xRot = -1.1F + model.head.xRot - aim;
			primary.yRot = model.head.yRot - side * 0.1F;
			if (!keepOtherArm)
			{
				support.xRot = -1.2F + model.head.xRot - aim;
				support.yRot = model.head.yRot + side * 0.5F;
			}
			if (ads)
				model.head.zRot = -side * 0.2F;
		}
	}

	static Grip twoHandedGrip(PlayerModel<?> model, Player player, HumanoidArm hand, ItemStack stack, Matrix4f socket)
	{
		if (socket == null || player.isSwimming() || player == BlasterSight.firstPersonPlayer()
				|| !(hand == player.getMainArm() ? player.getOffhandItem() : player.getMainHandItem()).isEmpty())
			return null;
		boolean left = hand == HumanoidArm.LEFT;
		var primary = armPivot(left ? model.leftArm : model.rightArm);
		var support = armPivot(left ? model.rightArm : model.leftArm);
		boolean ads = BlasterItem.state(stack).isAiming();
		boolean patrol = player.getData(Blasters.PATROL);
		int side = left ? -1 : 1;
		float yaw = Mth.clamp(model.head.yRot, -0.62F, 0.62F) - side * (patrol ? 0.78F : ads ? 0.22F : 0.42F);
		float pitch = Mth.clamp(model.head.xRot, -0.75F, 0.9F) + (patrol ? 0.65F : ads ? 0F : 0.22F);
		var rotation = new Quaternionf().rotationYXZ(yaw, pitch, Mth.PI);
		var gripOffset = rotation.transform(socket.getTranslation(new Vector3f()).mul(LegacyBlasterRenderer.MODEL_SCALE));

		// The dominant wrist lies on both reach spheres, one centered at each shoulder
		// after shifting the support shoulder by the distance between the model's grips.
		var shifted = support.sub(gripOffset);
		var axis = shifted.sub(primary, new Vector3f());
		float separation = axis.length();
		float radius = Mth.sqrt(Math.max(0, WRIST_REACH * WRIST_REACH - separation * separation / 4));
		axis.div(separation);
		var direction = new Vector3f(0, patrol ? 1.2F : ads ? 0.12F : 0.55F, -1);
		direction.fma(-direction.dot(axis), axis).normalize(radius);
		var wrist = primary.lerp(shifted, 0.5F).add(direction);
		return new Grip(wrist, gripOffset.add(wrist), rotation);
	}

	private static Vector3f armPivot(ModelPart arm)
	{
		return new Vector3f(arm.x / 16, arm.y / 16, arm.z / 16);
	}

	private static void pointArmAt(ModelPart arm, Vector3f target)
	{
		var direction = target.sub(armPivot(arm), new Vector3f());
		arm.setRotation((float) Math.atan2(direction.z, Mth.sqrt(direction.x * direction.x + direction.y * direction.y)),
				0, (float) Math.atan2(-direction.x, direction.y));
	}

	record Grip(Vector3f primary, Vector3f support, Quaternionf rotation) {}

	private static void dual(PlayerModel<?> model, Player player, float limbAngle, float limbDistance, float age, boolean patrol)
	{
		float bounce = limbDistance * Mth.sin(limbAngle / 2F) * 0.1F;
		float leftBreath = Mth.sin(age / 15F + player.getId()) * 0.01F;
		float rightBreath = Mth.cos(age / 15F - player.getId()) * 0.01F;
		float blend = walkBlend(limbDistance);
		if (patrol)
		{
			lerp(model.leftArm, 1 - blend, -2.424F + bounce + leftBreath, -0.18F, 0.09F);
			lerp(model.rightArm, 1 - blend, -2.424F - bounce + rightBreath, 0.18F, -0.09F);
		}
		else
		{
			lerp(model.leftArm, 1, -1.526F + leftBreath, 0, -0.18F);
			lerp(model.rightArm, 1, -1.526F + rightBreath, 0, 0.18F);
			lerp(model.leftArm, blend, -0.718F - bounce + leftBreath, 0.09F, 0.359F);
			lerp(model.rightArm, blend, -0.628F + bounce + rightBreath, -0.539F, -0.359F);
		}
	}

	private static float walkBlend(float distance)
	{
		float remaining = 1 - Mth.clamp(Mth.square(distance / 0.8F), 0, 1);
		return 1 - remaining * remaining * remaining;
	}

	private static void lerp(ModelPart arm, float amount, float pitch, float yaw, float roll)
	{
		arm.xRot = lerpAngle(amount, arm.xRot, pitch);
		arm.yRot = lerpAngle(amount, arm.yRot, yaw);
		arm.zRot = lerpAngle(amount, arm.zRot, roll);
	}

	private static float lerpAngle(float amount, float from, float to)
	{
		return Mth.rotLerp(amount, from * Mth.RAD_TO_DEG, to * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
	}

	private LegacyBlasterPose() {}
}
