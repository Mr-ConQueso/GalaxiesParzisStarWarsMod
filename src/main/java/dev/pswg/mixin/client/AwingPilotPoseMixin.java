package dev.pswg.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.pswg.vehicles.Ship;
import dev.pswg.vehicles.Vehicles;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(LivingEntityRenderer.class)
abstract class AwingPilotPoseMixin
{
	@WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V"))
	private void pswg$rotatePilot(LivingEntityRenderer<?, ?> renderer, LivingEntity rider, PoseStack pose, float age,
	                              float yaw, float partial, float scale, Operation<Void> setup)
	{
		if (rider.getVehicle() instanceof Ship ship && ship.kind() == Vehicles.Kind.A_WING)
		{
			var offset = ship.pilotPosition(partial, 0).subtract(rider.getPosition(partial)).scale(1D / scale);
			pose.translate(offset.x, offset.y, offset.z);
			pose.mulPose(ship.orientation(partial));
		}
		else
			setup.call(renderer, rider, pose, age, yaw, partial, scale);
	}

	@ModifyArgs(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
	private void pswg$alignPilotHead(Args args)
	{
		Entity rider = args.get(0);
		if (rider.getVehicle() instanceof Ship ship && ship.kind() == Vehicles.Kind.A_WING)
		{
			// The body already follows the ship's yaw and pitch.
			args.set(4, 0F);
			args.set(5, 0F);
		}
	}
}
