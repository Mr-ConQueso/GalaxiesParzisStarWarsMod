package dev.pswg.species.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.swbb.client.render.NpcReactionRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Mob;

final class SwbbSpeciesHumanoidClient
{
	private SwbbSpeciesHumanoidClient() {}

	static void renderReaction(Mob actor, float partial, PoseStack pose, MultiBufferSource buffers)
	{
		NpcReactionRenderer.render(actor, partial, pose, buffers);
	}
}
