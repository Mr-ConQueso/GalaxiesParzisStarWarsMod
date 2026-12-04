package dev.pswg.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.pswg.vehicles.client.VehicleClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class VehicleMouseMixin
{
	@Shadow private double accumulatedDX;
	@Shadow private double accumulatedDY;

	@Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
	private void pswg$pilotMouse(double frameTime, CallbackInfo callback)
	{
		if (VehicleClient.collectMouse(accumulatedDX, accumulatedDY))
			callback.cancel();
	}

	@WrapOperation(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void pswg$xWingMouse(LocalPlayer player, double horizontal, double vertical, Operation<Void> original)
	{
		if (!VehicleClient.steerXWing(player, horizontal, vertical))
			original.call(player, horizontal, vertical);
	}
}
