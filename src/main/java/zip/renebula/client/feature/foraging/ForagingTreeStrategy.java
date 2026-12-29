package zip.renebula.client.feature.foraging;

import zip.renebula.client.event.RenderEvents.Render3DEvent;

public interface ForagingTreeStrategy {
   boolean needsNewTreeTarget();

   ForagingTreeCluster getActiveTreeTarget();

   String getStrategyStatusText();

   void tickTreeMovement();

   void renderTreeOverlay(Render3DEvent render3DEvent);

   void resetTreeState();

   void tickTreeChopping();

   void stopTreeStrategy();
}
