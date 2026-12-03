package dev.pswg.gadgets.client;

import dev.pswg.gadgets.Demolitions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.util.Mth;

public final class SonicAudio
{
	private static final int MUFFLE_TICKS = 50;
	private static final int FADE_TICKS = 10;
	private static ClientLevel blastLevel;
	private static int ticksRemaining;
	private static int dampening;

	public static void start()
	{
		var level = Minecraft.getInstance().level;
		if (blastLevel != level)
			dampening = 0;
		blastLevel = level;
		ticksRemaining = MUFFLE_TICKS;
	}

	public static boolean tick()
	{
		int previous = dampening;
		if (blastLevel == null || blastLevel != Minecraft.getInstance().level)
		{
			blastLevel = null;
			ticksRemaining = dampening = 0;
		}
		else if (ticksRemaining > 0)
		{
			ticksRemaining--;
			dampening = Math.min(dampening + 1, FADE_TICKS);
		}
		else if (dampening > 0)
			dampening--;

		if (ticksRemaining == 0 && dampening == 0)
			blastLevel = null;
		return previous != dampening;
	}

	public static float gain(SoundInstance sound)
	{
		if (dampening == 0 || Demolitions.SONIC_BLAST_ID.equals(sound.getLocation()))
			return 1F;
		// Keep channels alive so loops and music recover at the original volume.
		return Mth.lerp((float) dampening / FADE_TICKS, 1F, 0.01F);
	}

	private SonicAudio() {}
}
