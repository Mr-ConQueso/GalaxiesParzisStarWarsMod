package dev.pswg.mixin.client;

import dev.pswg.blasters.client.BlasterSight;
import dev.pswg.gadgets.client.ElectrobinocularView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class ScopedMouseMixin
{
	@Shadow private double accumulatedDX;
	@Shadow private double accumulatedDY;

	@Inject(method = "turnPlayer", at = @At("HEAD"))
	private void pswg$scaleScopedAim(double timeDelta, CallbackInfo callback)
	{
		float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
		float scale = ElectrobinocularView.projectionScale(partial) / BlasterSight.zoom(partial);
		accumulatedDX *= scale;
		accumulatedDY *= scale;
	}
}
