package dev.pswg.gametest;

import com.swbb.dialogue.DialogueDataManager;
import com.swbb.entity.base.SwbbVillagerEntity;
import com.swbb.reputation.ReputationFaction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

final class SwbbHumanoidChecks
{
	private SwbbHumanoidChecks() {}

	static void verify(GameTestHelper test, Mob humanoid, ServerPlayer player)
	{
		test.assertTrue(humanoid instanceof SwbbVillagerEntity, "Humanoids use the SWBB village NPC base");
		var npc = (SwbbVillagerEntity)humanoid;
		test.assertValueEqual(npc.getName(), npc.getType().getDescription(), "The dialogue speaker uses the humanoid display name");
		test.assertTrue(DialogueDataManager.forEntity(npc).isPresent(), "SWBB loads dialogue for the humanoid type");

		var faction = ReputationFaction.REBEL_ALLIANCE;
		ReputationFaction.assign(npc, faction);
		var copy = npc.getType().create(test.getLevel());
		copy.load(npc.saveWithoutId(new CompoundTag()));
		test.assertValueEqual(ReputationFaction.affiliation(copy), faction, "SWBB affiliation survives reload");

		npc.setOnGround(true);
		npc.townAnimations().onPlayerInteraction(player);
		test.assertValueEqual(npc.townAnimations().snapshot().getString("clip"), "greet", "NPC uses the native SWBB greeting clip");
	}
}
