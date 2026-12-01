package dev.pswg.species;

import dev.pswg.species.Species.Appearance;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public interface SpeciesActor
{
	Appearance appearance();
	void appearance(Appearance appearance);

	default boolean canEditAppearance() { return true; }

	default InteractionResult editAppearance(LivingEntity actor, Player player, InteractionHand hand)
	{
		if (!actor.isAlive() || !canEditAppearance() || player.isSpectator()
				|| !player.getItemInHand(hand).is(SpeciesItems.WIZARD.get()))
			return InteractionResult.PASS;
		if (player instanceof ServerPlayer server)
			SpeciesNetwork.open(server, actor.getId(), appearance());
		return InteractionResult.sidedSuccess(actor.level().isClientSide);
	}
}
