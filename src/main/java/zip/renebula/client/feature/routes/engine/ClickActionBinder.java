package zip.renebula.client.feature.routes.engine;

import net.minecraft.world.inventory.ClickAction;
import zip.renebula.client.core.BehaviorTreeBuilder;
import zip.renebula.client.feature.combat.weapons.CombatTargetProvider;
import zip.renebula.client.skyblock.npc.SkyblockNpcTarget;
import zip.renebula.client.util.player.InteractWithAction;
import zip.renebula.client.util.rotation.core.AimSettings;

public final class ClickActionBinder {
   public static final void enqueueClickAction(
      BehaviorTreeBuilder behaviorTreeBuilder, SkyblockNpcTarget skyblockNpcTarget, ClickAction clickAction, AimSettings aimSettings, double doubleVal, double doubleVal2, boolean flag
   ) {
      behaviorTreeBuilder.appendChildNode(new InteractWithAction(new CombatTargetProvider.FromNpcTarget(skyblockNpcTarget, doubleVal2), clickAction, aimSettings, doubleVal, flag));
   }
}
