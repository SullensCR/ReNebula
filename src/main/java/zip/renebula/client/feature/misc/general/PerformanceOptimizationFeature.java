package zip.renebula.client.feature.misc.general;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import zip.renebula.client.config.ConfigManager;
import zip.renebula.client.config.setting.ActionSetting;
import zip.renebula.client.config.setting.BannerSetting;
import zip.renebula.client.config.setting.ColorSetting;
import zip.renebula.client.config.setting.DropdownSetting;
import zip.renebula.client.config.setting.ItemFilterSetting;
import zip.renebula.client.config.setting.KeybindSetting;
import zip.renebula.client.config.setting.MultiSelectSetting;
import zip.renebula.client.config.setting.NamedSettingOption;
import zip.renebula.client.config.setting.OrderableMultiSelectSetting;
import zip.renebula.client.config.setting.RangeSliderSetting;
import zip.renebula.client.config.setting.RouteOptionSetting;
import zip.renebula.client.config.setting.SettingCategory;
import zip.renebula.client.config.setting.SliderSetting;
import zip.renebula.client.config.setting.StringListSetting;
import zip.renebula.client.config.setting.TextSetting;
import zip.renebula.client.config.setting.ToggleSetting;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.MiscModule;

public final class PerformanceOptimizationFeature implements FeatureBase {
   public static final PerformanceOptimizationFeature INSTANCE = new PerformanceOptimizationFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(PerformanceOptimizationFeature.class, "optimizationMode", "getOptimizationMode()Z", 0),
         new PropertyReference1Impl(PerformanceOptimizationFeature.class, "optimizationRenderDistance", "getOptimizationRenderDistance()Ljava/lang/Number;", 0),
         new PropertyReference1Impl(PerformanceOptimizationFeature.class, "optimizationFpsLimit", "getOptimizationFpsLimit()Ljava/lang/Number;", 0),
         new PropertyReference1Impl(PerformanceOptimizationFeature.class, "stopRenderingWorld", "getStopRenderingWorld()Z", 0)
      };
   public static final SettingCategory optimizationCategory = ConfigManager.getOrCreateCategoryWithDefaults(MiscModule.INSTANCE.getConfigManager(), "Optimization", null, 2, null);
   public static final ToggleSetting optimizationModeSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Optimization Mode", "Reduce render distance and FPS while a macro is running to improve performance", null, null, 24, null
   );
   public static final SliderSetting optimizationRenderDistanceSetting = FeatureBase.numberSettingWithDefaults(
      INSTANCE, 2.0, "Render Distance", null, 1.0, 12.0, 0, null, ((kotlin.jvm.functions.Function0) PerformanceOptimizationFeature::shouldOptimizationModeNow), null, 324, null
   );
   public static final SliderSetting optimizationFpsLimitSetting = FeatureBase.numberSettingWithDefaults(
      INSTANCE, 30.0, "FPS Limit", null, 20.0, 90.0, 0, null, ((kotlin.jvm.functions.Function0) PerformanceOptimizationFeature::shouldOptimizationMode), null, 324, null
   );
   public static final ToggleSetting stopRenderingWorldSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Stop Rendering World", null, ((kotlin.jvm.functions.Function0) PerformanceOptimizationFeature::shouldOptimizationModeSafe), null, 20, null
   );

   public static final boolean shouldOptimizationMode() {
      return !INSTANCE.getOptimizationMode();
   }


   public final Number getOptimizationFpsLimit() {
      return (Number)optimizationFpsLimitSetting.getValueDelegate(this, DELEGATED_PROPERTIES[2]);
   }

   public final boolean getStopRenderingWorld() {
      return (Boolean)stopRenderingWorldSetting.getValueDelegate(this, DELEGATED_PROPERTIES[3]);
   }


   public final boolean getOptimizationMode() {
      return (Boolean)optimizationModeSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }



   public static final boolean shouldOptimizationModeNow() {
      return !INSTANCE.getOptimizationMode();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return optimizationCategory;
   }











   public final Number getOptimizationRenderDistance() {
      return (Number)optimizationRenderDistanceSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }

   public static final boolean shouldOptimizationModeSafe() {
      return !INSTANCE.getOptimizationMode();
   }

}
