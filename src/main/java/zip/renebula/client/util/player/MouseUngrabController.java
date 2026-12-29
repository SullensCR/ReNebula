package zip.renebula.client.util.player;

import me.kbrewster.eventbus.Subscribe;
import zip.renebula.client.config.ClientGeneralSettings;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.event.DungeonAndMacroEvents.MacroLifecycleEvent;

public final class MouseUngrabController {
   public static final MouseUngrabController INSTANCE = new MouseUngrabController();
   public static boolean mouseUngrabbed;

   @Subscribe
   public final void onStopped(MacroLifecycleEvent.Stopped stopped) {
      if (mouseUngrabbed) {
         this.requestRegrab();
      }
   }

   public final void toggleUngrab() {
      if (mouseUngrabbed) {
         this.requestRegrab();
      } else {
         this.requestUngrab();
      }
   }

   public final void requestUngrab() {
      NebulaRuntime.processCompletionCallbackSecondary(((Runnable) MouseUngrabController::performUngrab));
   }

   public static final void performUngrab() {
      if (!mouseUngrabbed) {
         mouseUngrabbed = true;
         MinecraftAccessor.getInstance().options.pauseOnLostFocus = false;
         MinecraftAccessor.getInstance().mouseHandler.releaseMouse();
      }
   }

   public final boolean isMouseUngrabbed() {
      return mouseUngrabbed;
   }

   public final void requestRegrab() {
      NebulaRuntime.processCompletionCallbackSecondary(((Runnable) MouseUngrabController::performRegrab));
   }

   @Subscribe
   public final void onResumed(MacroLifecycleEvent.Resumed resumed) {
      if (ClientGeneralSettings.INSTANCE.getMouseUngrabOnMacroStart() && !mouseUngrabbed) {
         this.requestUngrab();
      }
   }

   public static final void performRegrab() {
      if (mouseUngrabbed) {
         mouseUngrabbed = false;
         MinecraftAccessor.getInstance().mouseHandler.grabMouse();
         MinecraftAccessor.getInstance().missTime = 0;
      }
   }
}
