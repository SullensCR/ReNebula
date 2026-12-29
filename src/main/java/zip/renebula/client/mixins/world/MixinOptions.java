package zip.renebula.client.mixins.world;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.feature.misc.general.PerformanceOptimizationFeature;

@Mixin({Options.class})
public class MixinOptions {
   @ModifyReturnValue(
      method = {"getEffectiveRenderDistance"},
      at = {@At("RETURN")}
   )
   private int computeCount(int idx) {
      return PerformanceOptimizationFeature.INSTANCE.getOptimizationMode() && MacroLifecycleManager.INSTANCE.hasState()
         ? Math.min(idx, PerformanceOptimizationFeature.INSTANCE.getOptimizationRenderDistance().intValue())
         : idx;
   }
}
