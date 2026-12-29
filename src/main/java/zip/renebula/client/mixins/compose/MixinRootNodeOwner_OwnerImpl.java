package zip.renebula.client.mixins.compose;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import zip.renebula.client.ui.ComposePlatformInit;

@Mixin(
   targets = {"androidx.compose.ui.node.RootNodeOwner$OwnerImpl"},
   remap = false
)
public abstract class MixinRootNodeOwner_OwnerImpl {
   @Inject(
      method = {"getGraphicsContext()Landroidx/compose/ui/graphics/GraphicsContext;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void processCallbackInfoReturnable(CallbackInfoReturnable callbackInfoReturnable) {
      callbackInfoReturnable.setReturnValue(ComposePlatformInit.getLayerSurface());
   }

   @Inject(
      method = {"getFontLoader()Landroidx/compose/ui/text/font/Font$ResourceLoader;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void processCallbackInfoReturnablePrimary(CallbackInfoReturnable callbackInfoReturnable) {
      callbackInfoReturnable.setReturnValue(ComposePlatformInit.getResourceLoader());
   }
}
