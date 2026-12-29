package zip.renebula.client.feature.foraging;

import kotlin.jvm.functions.Function2;
import zip.renebula.client.core.BehaviorConditionNode;
import zip.renebula.client.core.BehaviorTreeBuilder;

public final class BehaviorTreeConditionDsl {
   public static final void addCondition(BehaviorTreeBuilder behaviorTreeBuilder, Function2 block) {
      behaviorTreeBuilder.appendChildNode(new BehaviorConditionNode(block));
   }
}
