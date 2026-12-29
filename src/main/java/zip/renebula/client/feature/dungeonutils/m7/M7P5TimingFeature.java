package zip.renebula.client.feature.dungeonutils.m7;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.Arrays;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.ranges.RangesKt;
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
import zip.renebula.client.feature.dungeonsolvers.puzzle.M7DragonDeathTracker;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;

import zip.renebula.client.feature.dungeonutils.room.DungeonListener;
public final class M7P5TimingFeature implements FeatureBase {
   public static final M7P5TimingFeature INSTANCE = new M7P5TimingFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(M7P5TimingFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(M7P5TimingFeature.class, "clock", "getClock()I", 0)
      };
   public static final SettingCategory m7P5TimingCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "M7 P5 Timing", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Wither King Split HUD", null, null, null, 28, null);
   public static final DropdownSetting clockDelegate;


   public final String getText() {
      M7DragonDeathTracker health = DungeonListener.INSTANCE.getHealth();
      Long altTimestamp = DungeonListener.INSTANCE.getAltTimestamp();
      long val = altTimestamp.longValue();
      double value = (double)RangesKt.coerceAtLeast(
            ((val > 0L ? altTimestamp : null) != null ? val > 0L ? altTimestamp : null : System.nanoTime()) - DungeonListener.INSTANCE.getSecondaryTimestamp(), 0L
         )
         / 1.0E9;
      Long primaryTimestamp = health.getPrimaryTimestamp();
      double value2 = (double)RangesKt.coerceAtLeast((primaryTimestamp != null ? primaryTimestamp : DungeonListener.INSTANCE.getTimestampSecondary()) - health.getTimestamp(), 0L) / 20.0;
      String str;
      switch (this.getClock()) {
         case 0:
            String text = "Wither King: %.2fs";
            Object[] objs = new Object[]{value};
            str = String.format(text, objs);
            break;
         case 1:
            String text2 = "Wither King: %.2fs server";
            Object[] objs2 = new Object[]{value2};
            str = String.format(text2, objs2);
            break;
         default:
            String text3 = "Wither King: %.2fs | %.2fs server | %.2fs lag";
            Object[] objs3 = new Object[]{value, value2, value - value2};
            str = String.format(text3, objs3);
      }

      return str;
   }





   @Override
   public SettingCategory getSettingCategory() {
      return m7P5TimingCategory;
   }











   static {
FeatureBase featureBase = INSTANCE;
      String[] strs = new String[]{"Real Time", "Server Time", "Both"};
      clockDelegate = FeatureBase.selectorSettingWithDefaults(featureBase, 2, "HUD Time Display", null, strs, ((kotlin.jvm.functions.Function0) M7P5TimingFeature::shouldTimingReady), null, 36, null);
   }

   public static final boolean shouldTimingReady() {
      return !INSTANCE.getEnabled();
   }


   public final boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   public final int getClock() {
      return ((Number)clockDelegate.getValueDelegate(this, DELEGATED_PROPERTIES[1])).intValue();
   }
}
