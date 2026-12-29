package zip.renebula.client.module.misc;

import java.util.List;
import kotlin.collections.CollectionsKt;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.economy.tracker.ProfitTrackerFeature;
import zip.renebula.client.feature.failsafes.reaction.BanwaveHandlerFeature;
import zip.renebula.client.feature.failsafes.reaction.MacroBreaksFeature;
import zip.renebula.client.feature.misc.general.AutoSellFeature;
import zip.renebula.client.feature.misc.general.HardRestartFeature;
import zip.renebula.client.feature.misc.general.JerryHandlerFeature;
import zip.renebula.client.feature.misc.general.MouseHandFeature;
import zip.renebula.client.feature.misc.general.PerformanceOptimizationFeature;
import zip.renebula.client.feature.misc.general.PrimalFearHandlerFeature;
import zip.renebula.client.feature.misc.general.SchedulerFeature;
import zip.renebula.client.module.FeatureModule;

public final class MiscModule extends FeatureModule {
   public static final MiscModule INSTANCE = new MiscModule();
   public static final String SHAPES = "shapes";
   public static List ITEMS;
   @Override
   public void registerFeatures() {
      super.registerFeatures();
      MouseHandFeature.INSTANCE.updateMouseHandFallback();
   }

   @Override
   public String getIconName() {
      return SHAPES;
   }

   @Override
   public List getEventListeners() {
      ensureListsInitialized();
      return ITEMS;
   }

   public MiscModule() {
      super("Misc", "Misc", "General macro settings like scheduling, banwave handling and detection mitigation.");
   }



   private static volatile boolean listsInitialized = false;

   private static synchronized void ensureListsInitialized() {
      if (listsInitialized) {
         return;
      }
         FeatureBase[] featureBases = new FeatureBase[]{
            SchedulerFeature.INSTANCE,
            BanwaveHandlerFeature.INSTANCE,
            MacroBreaksFeature.INSTANCE,
            AutoSellFeature.INSTANCE,
            PrimalFearHandlerFeature.INSTANCE,
            JerryHandlerFeature.INSTANCE,
            ProfitTrackerFeature.INSTANCE,
            PerformanceOptimizationFeature.INSTANCE,
            HardRestartFeature.INSTANCE,
            MouseHandFeature.INSTANCE
         };
         ITEMS = CollectionsKt.listOf(featureBases);
      listsInitialized = true;
   }
}
