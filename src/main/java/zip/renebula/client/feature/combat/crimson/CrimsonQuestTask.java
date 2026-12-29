package zip.renebula.client.feature.combat.crimson;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import zip.renebula.client.api.TaskStepResult;
import zip.renebula.client.event.WorldEvents.BlockUpdateEvent;

public interface CrimsonQuestTask {
   default boolean requiresWeaponSwap() {
      return false;
   }

   default void onBlockChanged(BlockUpdateEvent.Changed changed) {
   }

   void cleanup();

   TaskStepResult tickQuest();

   void startQuest();

   String getStatusText();

   default void onChatReceived(String str, Component component) {
   }

   BlockPos getTargetPos();

   default boolean isCombatActive() {
      return false;
   }

   default String getSubStatus() {
      return null;
   }
}
