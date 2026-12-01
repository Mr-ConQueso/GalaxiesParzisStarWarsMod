package dev.pswg.mixin.client;

import dev.pswg.plate.Plates;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class PlateArmPoseMixin
{
	@Shadow @Final public ModelPart head;
	@Shadow @Final public ModelPart rightArm;
	@Shadow @Final public ModelPart leftArm;

	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void pswg$posePlateArms(LivingEntity entity, float limbAngle, float limbDistance, float age,
	                                 float headYaw, float headPitch, CallbackInfo callback)
	{
		if (entity.isSwimming())
			return;
		boolean mainIsRight = entity.getMainArm() == HumanoidArm.RIGHT;
		float bounce = limbDistance * Mth.sin(limbAngle / 2F) * 0.05F;
		if (Plates.isPlate(entity.getMainHandItem()))
			pswg$posePlateArm(mainIsRight ? rightArm : leftArm, bounce);
		if (Plates.isPlate(entity.getOffhandItem()))
			pswg$posePlateArm(mainIsRight ? leftArm : rightArm, bounce);
	}

	@Unique
	private void pswg$posePlateArm(ModelPart arm, float bounce)
	{
		arm.xRot = -1.35F + head.xRot + bounce;
		arm.yRot = 0.1F + head.yRot;
	}
}
