package zip.renebula.client.duck;

import zip.renebula.client.event.RenderEvents.LivingEntityScaleEvent;

public interface EntityModelScaleAccess {
   LivingEntityScaleEvent.NoneOption nebulaClient$getModelScaleTarget();

   void nebulaClient$setModelScaleTarget(LivingEntityScaleEvent.NoneOption noneOption);
}
