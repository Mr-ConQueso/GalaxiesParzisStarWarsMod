package dev.pswg.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.pswg.gadgets.client.SonicAudio;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(SoundEngine.class)
public abstract class SonicSoundEngineMixin
{
	@Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;
	@Shadow protected abstract float calculateVolume(SoundInstance sound);

	// As in Alex's Caves, apply the blast gain per channel and refresh sounds already playing.
	@ModifyReturnValue(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"))
	private float pswg$muffleActiveSound(float volume, SoundInstance sound)
	{
		return volume * SonicAudio.gain(sound);
	}

	// 1.21.1 uses the other volume overload when it first plays a sound.
	@WrapOperation(method = "play", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
	private float pswg$muffleNewSound(SoundEngine engine, float volume, SoundSource source, Operation<Float> original, SoundInstance sound)
	{
		return original.call(engine, volume, source) * SonicAudio.gain(sound);
	}

	@Inject(method = "tickNonPaused", at = @At("TAIL"))
	private void pswg$refreshChannelVolumes(CallbackInfo callback)
	{
		if (SonicAudio.tick())
			instanceToChannel.forEach((sound, handle) -> {
				float volume = calculateVolume(sound);
				handle.execute(channel -> channel.setVolume(volume));
			});
	}
}
