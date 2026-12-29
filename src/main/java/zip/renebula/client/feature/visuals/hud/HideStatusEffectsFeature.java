package zip.renebula.client.feature.visuals.hud;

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
import zip.renebula.client.module.general.VisualsModule;

public final class HideStatusEffectsFeature implements FeatureBase {
   public static final HideStatusEffectsFeature INSTANCE = new HideStatusEffectsFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(HideStatusEffectsFeature.class, "hidePotionEffects", "getHidePotionEffects()Z", 0),
         new PropertyReference1Impl(HideStatusEffectsFeature.class, "hideInventoryPotionEffects", "getHideInventoryPotionEffects()Z", 0)
      };
   public static final SettingCategory hideStatusEffectsCategory = ConfigManager.getOrCreateCategoryWithDefaults(VisualsModule.INSTANCE.getConfigManager(), "Hide Status Effects", null, 2, null);
   public static final ToggleSetting hidePotionEffectsSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, true, "Hide Potion Effects", "Hides active potion effect icons from the in-game HUD.", null, null, 24, null
   );
   public static final ToggleSetting hideInventoryPotionEffectsSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, true, "Hide Inventory Potion Effects", "Hides active potion effects from inventory screens.", null, null, 24, null
   );

   public final boolean getHidePotionEffects() {
      return (Boolean)hidePotionEffectsSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   public final boolean getHideInventoryPotionEffects() {
      return (Boolean)hideInventoryPotionEffectsSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return hideStatusEffectsCategory;
   }











}
