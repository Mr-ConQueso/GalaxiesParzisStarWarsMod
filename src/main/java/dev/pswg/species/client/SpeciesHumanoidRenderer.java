package dev.pswg.species.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.pswg.species.SpeciesActor;
import dev.pswg.species.SpeciesItems;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.Mob;

final class SpeciesHumanoidRenderer<T extends Mob> extends SpeciesEntityRenderer<T>
{
	SpeciesHumanoidRenderer(EntityRendererProvider.Context context)
	{
		super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F, null,
				DefaultPlayerSkin.getDefaultTexture(), actor -> ((SpeciesActor) actor).appearance());
		addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
				new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
		addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
	}

	@Override
	public void render(T actor, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light)
	{
		// The shared LivingEntityRenderer already receives SWBB's town and greeting poses.
		super.render(actor, yaw, partial, pose, buffers, light);
		if (SpeciesItems.usesSwbbHumanoid() && !SpeciesClient.isPreview(actor))
			SwbbSpeciesHumanoidClient.renderReaction(actor, partial, pose, buffers);
	}

	@Override
	protected PlayerModel<T> createModel(ModelPart root)
	{
		return new PlayerModel<>(root, false)
		{
			@Override
			public void setupAnim(T actor, float swing, float amount, float age, float yaw, float pitch)
			{
				super.setupAnim(actor, swing, amount, age, yaw, pitch);
				SpeciesClient.animate(this, actor, appearance(actor), yaw, pitch);
			}
		};
	}
}
