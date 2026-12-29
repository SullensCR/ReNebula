package zip.renebula.client.feature.mining.mineshaft.core;

import net.minecraft.world.phys.Vec3;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.ClientEvent;

import zip.renebula.client.feature.mining.MiningMacroFeature;
public final class MineshaftVectorUtil {



   public static final Vec3 toVec3(ShaftPoint shaftPoint) {
      return new Vec3(shaftPoint.getX(), shaftPoint.getY(), shaftPoint.getZ());
   }

   public static final double getRotationSpeedModifier() {
      return MacroLifecycleManager.INSTANCE.getActiveMacro() == MiningMacroFeature.INSTANCE ? MiningMacroFeature.INSTANCE.getRotationDurationMultiplier().doubleValue() : 1.0;
   }

   public static final ShaftPoint toPointDto(Vec3 vec) {
      return new ShaftPoint(vec.x, vec.y, vec.z);
   }

}
