package zip.renebula.client.feature.qol.misc;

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
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.skyblock.party.SkyBlockPartyTracker;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.util.text.NebulaChatLogger;

public final class AutoChatSwapFeature implements FeatureBase {
   public static final AutoChatSwapFeature INSTANCE = new AutoChatSwapFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(AutoChatSwapFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory autoChatSwapCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Auto Chat Swap", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Auto Chat Swap", "Automatically swaps to the appropriate chat channel based on current party status.", null, null, 24, null
   );
   public static boolean active;

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }






   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (this.getEnabled() && SkyBlockProfileTracker.INSTANCE.isActive()) {
         if (!active && SkyBlockPartyTracker.INSTANCE.getEntriesList() > 0) {
            NebulaChatLogger.valueWithDefaults("/chat p", false, 2, null);
            active = true;
         } else if (active && SkyBlockPartyTracker.INSTANCE.getEntriesList() == 0) {
            NebulaChatLogger.valueWithDefaults("/chat a", false, 2, null);
            active = false;
         }
      }
   }

   @Override
   public SettingCategory getSettingCategory() {
      return autoChatSwapCategory;
   }











}
