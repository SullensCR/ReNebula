package zip.renebula.client.feature.qol.fairysoul;

import androidx.compose.runtime.internal.StabilityInferred;
import kotlin.Unit;
import kotlin.jvm.JvmField;
import zip.renebula.client.api.MacroTravelTask;
import zip.renebula.client.feature.qol.FairySoulMacroFeature;
import zip.renebula.client.feature.routes.engine.RunRouteAction;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;

import zip.renebula.client.feature.misc.FairySoulStep;
public final class FairySoulRouteStep extends FairySoulStep {
   public final String routeName;
   public MacroTravelTask travelTask;
   public FairySoulStep.StepStatus stepOutcome;

   public FairySoulRouteStep(String routeName2) {
      super(null, 1, null);
      this.routeName = routeName2;
      this.stepOutcome = FairySoulStep.StepStatus.RUNNING;
   }

   @Override
   public FairySoulStep.StepStatus tickStep() {
      if (this.travelTask == null) {
         FairySoulMacroFeature.INSTANCE.setExternallyPaused(true);
         RunRouteAction runRouteAction = FairySoulMacroFeature.INSTANCE.resolveFailedTo(SkyBlockProfileTracker.INSTANCE.getEntry(), this.routeName);
         this.travelTask = runRouteAction;
         runRouteAction.start(
            ((kotlin.jvm.functions.Function0) () -> FairySoulRouteStep.onTravelSuccess(this)), ((kotlin.jvm.functions.Function1) str -> FairySoulRouteStep.onTravelFailure(this, (java.lang.String) str))
         );
      }

      return this.stepOutcome;
   }

   @Override
   public void cancelStep() {
      if (this.stepOutcome == FairySoulStep.StepStatus.RUNNING) {
         if (this.travelTask != null) {
            this.travelTask.cancel();
         }
      }

      FairySoulMacroFeature.INSTANCE.setExternallyPaused(false);
   }

   public static final Unit onTravelSuccess(FairySoulRouteStep fairySoulRouteStep) {
      fairySoulRouteStep.stepOutcome = FairySoulStep.StepStatus.DONE;
      return Unit.INSTANCE;
   }

   public static final Unit onTravelFailure(FairySoulRouteStep fairySoulRouteStep, String str) {
      fairySoulRouteStep.stepOutcome = FairySoulStep.StepStatus.RETRY;
      return Unit.INSTANCE;
   }
}
