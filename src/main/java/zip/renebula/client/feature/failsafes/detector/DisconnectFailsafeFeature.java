package zip.renebula.client.feature.failsafes.detector;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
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
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.FailsafeEvents.FailsafeDisconnectEvent;
import zip.renebula.client.event.ScreenOpenEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.mixins.gui.MixinDisconnectedScreen;
import zip.renebula.client.model.MacroInterruptType;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.FailsafesModule;
import zip.renebula.client.util.text.NebulaChatLogger;

import zip.renebula.client.feature.failsafes.FailsafeGeneralFeature;
public final class DisconnectFailsafeFeature implements FailsafeDetector, FeatureBase {
   public static final DisconnectFailsafeFeature INSTANCE = new DisconnectFailsafeFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(DisconnectFailsafeFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final String DISCONNECT_LABEL = "Disconnect";
   public static final SettingCategory failsafeSetting = ConfigManager.getOrCreateCategoryWithDefaults(
      FailsafesModule.INSTANCE.getConfigManager(), INSTANCE.getFailsafeName() + " Failsafe", null, 2, null
   );
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, true, "Enabled", null, null, null, 28, null);
   public static boolean active;
   public static final Set entries;

   @Override
   public String getFailsafeName() {
      return DISCONNECT_LABEL;
   }




   @Override
   public void triggerFailsafe(Object obj) {
      Component component = (Component)obj;
      NebulaChatLogger.logText(this.getFailsafeName(), "Disconnect failsafe triggered");
      NebulaChatLogger.logText(this.getFailsafeName(), "Reason: " + component.getString());
      active = false;
      WarpFailsafeFeature.INSTANCE.resetDetector();
      if (!new FailsafeDisconnectEvent(component).postEvent()) {
         FailsafeGeneralFeature.INSTANCE.triggerFailsafeAction(this, 0, obj);
         MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
         if (activeMacro != null) {
            MacroBase macroBase = activeMacro;
            MacroLifecycleManager.INSTANCE.scheduleMacroTransition(macroBase, MacroLifecycleManager.Mode.ERROR);
         }
      }
   }



   @Override
   public void resetDetector() {
      active = false;
   }

   @Override
   public boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return failsafeSetting;
   }












   static {
MacroInterruptType[] macroInterruptTypes = new MacroInterruptType[]{MacroInterruptType.SCHEDULER, MacroInterruptType.BANWAVE, MacroInterruptType.RECONNECT};
      entries = SetsKt.setOf(macroInterruptTypes);
   }

   public final void setActive(boolean flag) {
      active = flag;
   }


   @Subscribe
   public final void onScreenOpenEvent(ScreenOpenEvent screenOpenEvent) {
      Screen screen = screenOpenEvent.getScreen();
      if (screen instanceof DisconnectedScreen) {
         DisconnectedScreen disconnectedScreen = (screen instanceof DisconnectedScreen ? (DisconnectedScreen)screen : null);
         Iterable iterable = entries;
         MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
         if (!CollectionsKt.contains(iterable, activeMacro != null ? activeMacro.getPauseReason() : null)) {
            if (active) {
               active = false;
            } else {
               this.triggerFailsafe(((MixinDisconnectedScreen)disconnectedScreen).getDetails().reason());
            }
         }
      }
   }
}
