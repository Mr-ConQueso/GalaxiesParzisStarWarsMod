package dev.pswg.species.client;

import dev.pswg.Galaxies;
import dev.pswg.species.Mannequin;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.core.Rotations;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class MannequinRenderer extends SpeciesEntityRenderer<Mannequin>
{
	private static final ResourceLocation TEXTURE = Galaxies.id("textures/entity/mannequin.png");
	private static final ResourceLocation HUMAN = Galaxies.id("species/human");

	MannequinRenderer(EntityRendererProvider.Context context)
	{
		super(context, new PosedArmor(context.bakeLayer(ModelLayers.PLAYER)), 0, HUMAN, TEXTURE, Mannequin::appearance);
		addLayer(new HumanoidArmorLayer<>(this, new PosedArmor(context.bakeLayer(ModelLayers.ARMOR_STAND_INNER_ARMOR)),
				new PosedArmor(context.bakeLayer(ModelLayers.ARMOR_STAND_OUTER_ARMOR)), context.getModelManager()));
		addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
	}

	@Override
	protected HumanoidModel<Mannequin> createModel(ModelPart root)
	{
		return new PosedPlayer(root);
	}

	private static void rotation(ModelPart part, Rotations rotations)
	{
		part.setRotation(rotations.getX() * Mth.DEG_TO_RAD, rotations.getY() * Mth.DEG_TO_RAD, rotations.getZ() * Mth.DEG_TO_RAD);
	}

	private static void pose(HumanoidModel<Mannequin> model, Mannequin mannequin)
	{
		rotation(model.head, mannequin.getHeadPose());
		rotation(model.body, mannequin.getBodyPose());
		rotation(model.leftArm, mannequin.getLeftArmPose());
		rotation(model.rightArm, mannequin.getRightArmPose());
		rotation(model.leftLeg, mannequin.getLeftLegPose());
		rotation(model.rightLeg, mannequin.getRightLegPose());
		model.hat.copyFrom(model.head);
		SpeciesClient.animate(model, mannequin, SpeciesClient.appearance(mannequin, mannequin.appearance()), mannequin.getHeadPose().getY(), mannequin.getHeadPose().getX());
	}

	private static final class PosedArmor extends HumanoidModel<Mannequin>
	{
		PosedArmor(ModelPart root) { super(root); }
		@Override public void setupAnim(Mannequin actor, float swing, float amount, float age, float yaw, float pitch) { pose(this, actor); }
	}

	private static final class PosedPlayer extends PlayerModel<Mannequin>
	{
		PosedPlayer(ModelPart root) { super(root, false); }
		@Override
		public void setupAnim(Mannequin actor, float swing, float amount, float age, float yaw, float pitch)
		{
			pose(this, actor);
			jacket.copyFrom(body);
			leftSleeve.copyFrom(leftArm);
			rightSleeve.copyFrom(rightArm);
			leftPants.copyFrom(leftLeg);
			rightPants.copyFrom(rightLeg);
		}
	}
}
