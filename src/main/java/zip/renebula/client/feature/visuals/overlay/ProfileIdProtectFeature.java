package zip.renebula.client.feature.visuals.overlay;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.StringsKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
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
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.VisualsModule;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.feature.visuals.NickProtectFormatter;
public final class ProfileIdProtectFeature implements FeatureBase {
   public static final ProfileIdProtectFeature INSTANCE = new ProfileIdProtectFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(ProfileIdProtectFeature.class, "enabled", "getEnabled()Z", 0)};
   public static String label;
   public static final SettingCategory profileIdProtectCategory = ConfigManager.getOrCreateCategoryWithDefaults(VisualsModule.INSTANCE.getConfigManager(), "Profile ID Protect", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Profile ID Protect", "Hides the SkyBlock Profile ID line client-side", null, ((kotlin.jvm.functions.Function1) boolVal -> ProfileIdProtectFeature.onEnabled(((java.lang.Boolean) boolVal).booleanValue())), 8, null
   );





   public static final Unit onEnabled(boolean flag) {
      if (flag) {
         INSTANCE.applyLabel(SkyBlockProfileTracker.INSTANCE.getEXTENDED_TEXT());
      } else {
         INSTANCE.updateState();
      }

      return Unit.INSTANCE;
   }

   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (this.getEnabled()) {
         String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
         if (str.startsWith("Profile ID: ")) {
            String text = str.substring(12);
            this.applyLabel(text);
         }
      }
   }


   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   @Override
   public SettingCategory getSettingCategory() {
      return profileIdProtectCategory;
   }











   private void updateState() {
      if (label != null) {
         NickProtectFormatter.INSTANCE.applyLabel(label);
         label = null;
      }
   }

   private void applyLabel(String str) {
      String text = StringsKt.trim(str).toString();
      if (!StringsKt.isBlank(text)) {
         if (label != null) {
            if (Objects.equals(label, text)) {
               return;
            }

            this.updateState();
         }

         label = text;
         NickProtectFormatter.INSTANCE.applyLabel(text, "HIDDEN");
      }
   }

}
