package dev.pswg.gadgets.client;

import dev.pswg.GalaxiesConfig;
import dev.pswg.gadgets.Demolitions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Mth;

public final class SonicAudio
{
	private static ClientLevel blastLevel;
	private static int ticksRemaining;
	private static float dampening;

	public static void start()
	{
		var level = Minecraft.getInstance().level;
		if (blastLevel != level)
			dampening = 0;
		blastLevel = level;
		ticksRemaining = GalaxiesConfig.clientValue(GalaxiesConfig.SONIC_MUFFLE_TICKS);
	}

	public static boolean tick()
	{
		float previous = dampening;
		if (blastLevel == null || blastLevel != Minecraft.getInstance().level)
		{
			blastLevel = null;
			ticksRemaining = 0;
			dampening = 0;
		}
		else
		{
			float fade = 1F / GalaxiesConfig.clientValue(GalaxiesConfig.SONIC_MUFFLE_FADE_TICKS);
			if (ticksRemaining > 0)
			{
				ticksRemaining--;
				dampening = Math.min(dampening + fade, 1F);
			}
			else if (dampening > 0)
				dampening = Math.max(dampening - fade, 0F);
		}

		if (ticksRemaining == 0 && dampening == 0)
			blastLevel = null;
		return previous != dampening;
	}

	public static float gain(SoundInstance sound)
	{
		if (dampening == 0 || Demolitions.SONIC_BLAST_ID.equals(sound.getLocation()))
			return 1F;
		// Keep channels alive so loops and music recover at the original volume.
		return Mth.lerp(dampening, 1F, GalaxiesConfig.clientValue(GalaxiesConfig.SONIC_MUFFLE_VOLUME).floatValue());
	}

	private SonicAudio() {}
}
