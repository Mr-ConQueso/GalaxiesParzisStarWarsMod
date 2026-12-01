package dev.pswg.species.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.pswg.rendering.nem.NemModels;
import dev.pswg.species.Species.Appearance;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

abstract class SpeciesEntityRenderer<T extends LivingEntity> extends LivingEntityRenderer<T, HumanoidModel<T>>
{
	private final Map<ResourceLocation, HumanoidModel<T>> models = new HashMap<>();
	private final HumanoidModel<T> fallback;
	private final ResourceLocation defaultModel;
	private final ResourceLocation defaultTexture;
	private final Function<T, Appearance> appearance;
	private int version = -1;

	SpeciesEntityRenderer(EntityRendererProvider.Context context,
			HumanoidModel<T> fallback, float shadow, ResourceLocation defaultModel, ResourceLocation defaultTexture,
			Function<T, Appearance> appearance)
	{
		super(context, fallback, shadow);
		this.fallback = fallback;
		this.defaultModel = defaultModel;
		this.defaultTexture = defaultTexture;
		this.appearance = appearance;
	}

	protected abstract HumanoidModel<T> createModel(ModelPart root);

	protected final Appearance appearance(T actor)
	{
		return SpeciesClient.appearance(actor, appearance.apply(actor));
	}

	@Override
	public void render(T actor, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light)
	{
		if (version != NemModels.INSTANCE.version())
		{
			version = NemModels.INSTANCE.version();
			models.clear();
		}
		var appearance = appearance(actor);
		var id = appearance.profile() == null ? defaultModel : SpeciesClient.modelId(appearance);
		model = id == null ? fallback : models.computeIfAbsent(id, resource -> {
			var root = NemModels.INSTANCE.bake(resource);
			return root == null ? fallback : createModel(root);
		});
		super.render(actor, yaw, partial, pose, buffers, light);
	}

	@Override
	protected boolean shouldShowName(T actor)
	{
		return !SpeciesClient.isPreview(actor) && super.shouldShowName(actor)
				&& (actor.shouldShowName() || actor.hasCustomName() && actor == entityRenderDispatcher.crosshairPickEntity);
	}

	@Override
	public ResourceLocation getTextureLocation(T actor)
	{
		var texture = SpeciesClient.texture(appearance(actor));
		return texture == null ? defaultTexture : texture;
	}
}
