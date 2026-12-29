package zip.renebula.client.feature.visuals.environment;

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

public final class DisableWeatherFeature implements FeatureBase {
   public static final DisableWeatherFeature INSTANCE = new DisableWeatherFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(DisableWeatherFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory disableWeatherCategory = ConfigManager.getOrCreateCategoryWithDefaults(VisualsModule.INSTANCE.getConfigManager(), "Disable Weather", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Disable Weather", "Hides rain, snow and thunder, including their sounds and the darker sky.", null, null, 24, null
   );


   public final boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   @Override
   public SettingCategory getSettingCategory() {
      return disableWeatherCategory;
   }











}
