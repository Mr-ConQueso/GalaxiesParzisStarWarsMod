package dev.pswg.mobs.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import dev.pswg.Galaxies;
import dev.pswg.mobs.AnimatedCreature;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

final class CreatureAnimations extends SimpleJsonResourceReloadListener
{
	static final CreatureAnimations INSTANCE = new CreatureAnimations();
	private Map<ResourceLocation, AnimationDefinition> clips = Map.of();

	private CreatureAnimations()
	{
		super(new Gson(), "animations/creature");
	}

	AnimationDefinition get(AnimatedCreature creature, String name)
	{
		return clips.get(Galaxies.id(creature.kind().id + "/" + name));
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler)
	{
		var loaded = new HashMap<ResourceLocation, AnimationDefinition>();
		files.forEach((id, file) -> {
			try
			{
				var json = file.getAsJsonObject();
				float length = GsonHelper.getAsFloat(json, "length");
				boolean loop = GsonHelper.getAsBoolean(json, "loop", false);
				if (!Float.isFinite(length) || length < 0 || (loop && length == 0))
					throw new IllegalArgumentException("Invalid animation length " + length);
				var clip = AnimationDefinition.Builder.withLength(length);
				if (loop)
					clip.looping();
				GsonHelper.getAsJsonObject(json, "bones").entrySet().forEach(bone ->
						bone.getValue().getAsJsonObject().entrySet().forEach(channel ->
								clip.addAnimation(bone.getKey(), readChannel(channel.getKey(), channel.getValue()))));
				loaded.put(id, clip.build());
			}
			catch (RuntimeException exception)
			{
				Galaxies.LOGGER.error("Could not load creature animation {}", id, exception);
			}
		});
		clips = Map.copyOf(loaded);
	}

	private static AnimationChannel readChannel(String name, JsonElement data)
	{
		var target = switch (name)
		{
			case "position" -> AnimationChannel.Targets.POSITION;
			case "rotation" -> AnimationChannel.Targets.ROTATION;
			case "scale" -> AnimationChannel.Targets.SCALE;
			default -> throw new IllegalArgumentException("Unknown animation channel " + name);
		};
		var frames = new ArrayList<Keyframe>();
		for (var frame : data.getAsJsonArray())
		{
			var values = frame.getAsJsonArray();
			float x = values.get(1).getAsFloat();
			float y = values.get(2).getAsFloat();
			float z = values.get(3).getAsFloat();
			var transform = switch (name)
			{
				case "position" -> KeyframeAnimations.posVec(-x, y, z);
				case "rotation" -> KeyframeAnimations.degreeVec(-x, -y, z);
				default -> KeyframeAnimations.scaleVec(x, y, z);
			};
			frames.add(new Keyframe(values.get(0).getAsFloat(), transform, AnimationChannel.Interpolations.LINEAR));
		}
		return new AnimationChannel(target, frames.toArray(Keyframe[]::new));
	}
}
