package zip.renebula.client.feature.visuals.overlay;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffects;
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
import zip.renebula.client.event.WorldEvents.MobEffectUpdateEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.VisualsModule;

public final class AntiDebuffFeature implements FeatureBase {
   public static final AntiDebuffFeature INSTANCE = new AntiDebuffFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(AntiDebuffFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(AntiDebuffFeature.class, "hideOverlays", "getHideOverlays()Z", 0),
         new PropertyReference1Impl(AntiDebuffFeature.class, "hideFog", "getHideFog()Z", 0),
         new PropertyReference1Impl(AntiDebuffFeature.class, "warning", "getWarning()Lkotlin/Unit;", 0)
      };
   public static final SettingCategory antiDebuffCategory = ConfigManager.getOrCreateCategoryWithDefaults(VisualsModule.INSTANCE.getConfigManager(), "Anti Debuff", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Anti Debuff", "Removes blindness, nausea and darkness status effects.", null, null, 24, null
   );
   public static final ToggleSetting hideOverlaysSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Hide Overlays", "Removes water, lava and inside wall overlays.", ((kotlin.jvm.functions.Function0) AntiDebuffFeature::isInactiveSecondary), null, 16, null
   );
   public static final ToggleSetting hideFogSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Hide Fog", "Removes fog rendering, including lava.", ((kotlin.jvm.functions.Function0) AntiDebuffFeature::isInactivePrimary), null, 16, null
   );
   public static final BannerSetting hideFogWarning = FeatureBase.decoratorSettingWithDefaults(
      INSTANCE,
      "Hide Fog Warning",
      "Hide Fog will break LoD mods such as Voxy/Chunky/Distant Horizons!",
      BannerSetting.BannerLevel.WARNING,
      null,
      ((kotlin.jvm.functions.Function0) AntiDebuffFeature::isInactive),
      null,
      40,
      null
   );
   public static final Set itemSet;


   public final boolean getHideFog() {
      return (Boolean)hideFogSetting.getValueDelegate(this, DELEGATED_PROPERTIES[2]);
   }




   public final boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   public final boolean getHideOverlays() {
      return (Boolean)hideOverlaysSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }

   @Subscribe
   public final void onAdded(MobEffectUpdateEvent.Added added) {
      if (this.getEnabled() && itemSet.contains(added.getEffect().getEffect())) {
         added.cancel();
      }
   }

   public static final boolean isInactive() {
      return !INSTANCE.getEnabled();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return antiDebuffCategory;
   }











   public static final boolean isInactivePrimary() {
      return !INSTANCE.getEnabled();
   }

   static {
Holder[] holders = new Holder[]{MobEffects.BLINDNESS, MobEffects.NAUSEA, MobEffects.DARKNESS};
      itemSet = SetsKt.setOf(holders);
   }

   public static final boolean isInactiveSecondary() {
      return !INSTANCE.getEnabled();
   }

}
