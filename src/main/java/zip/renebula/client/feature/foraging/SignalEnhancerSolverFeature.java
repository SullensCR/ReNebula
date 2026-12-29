package zip.renebula.client.feature.foraging;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.FunctionReferenceImpl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.StringsKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import zip.renebula.client.config.setting.ActionSetting;
import zip.renebula.client.config.setting.BannerSetting;
import zip.renebula.client.config.setting.ColorSetting;
import zip.renebula.client.config.setting.DropdownSetting;
import zip.renebula.client.config.setting.ItemFilterSetting;
import zip.renebula.client.config.setting.KeybindSetting;
import zip.renebula.client.config.setting.MinMaxValue;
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
import zip.renebula.client.event.InventoryEvents.InventoryEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.text.NebulaChatLogger;
public final class SignalEnhancerSolverFeature implements FeatureBase {
   public static final SignalEnhancerSolverFeature INSTANCE = new SignalEnhancerSolverFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(SignalEnhancerSolverFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(
            SignalEnhancerSolverFeature.class, "clickDelay", "getClickDelay()Lzip/renebula/client/config/setting/MinMaxValue;", 0
         )
      };
   public static final SettingCategory execute = ForagingMacroFeature.INSTANCE.getSignalEnhancerSolverCategory();
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE,
      false,
      "Enable Signal Enhancer Solver",
      "Plays Upgrade Signal Strength for you when you open it at the Moonglade or Torrhus Beacon. It matches both signals' color, speed and pitch, then pauses and resumes each one until it steps with its reference. The Signal Enhancer is only used up once the game is won.",
      null,
      null,
      24,
      null
   );
   public static final RangeSliderSetting clickDelaySetting = FeatureBase.minMaxSettingWithDefaults(
      INSTANCE,
      250,
      400,
      "Click Delay",
      "How long to wait between clicks, in milliseconds. Resuming a signal doesn't wait, that click has to land as the reference steps.",
      100,
      1000,
      0,
      ((kotlin.jvm.functions.Function0) SignalEnhancerSolverFeature::isInactive),
      null,
      320,
      null
   );

   public static final Unit onLabel(String str) {
      BeaconMenuOpener.INSTANCE.applyLabel(str, ((kotlin.jvm.functions.Function0) () -> SignalEnhancerSolverFeature.computeTimestamp((SignalEnhancerSolverFeature)(INSTANCE))));
      return Unit.INSTANCE;
   }

   public static final long computeTimestamp(SignalEnhancerSolverFeature signalEnhancerSolverFeature) {
      return signalEnhancerSolverFeature.getTimestamp();
   }


   @Subscribe
   public final void onInventoryOpened(InventoryEvent.InventoryOpened inventoryOpened) {
      if (this.getEnabled()
         && !BeaconSolverFeature.INSTANCE.isRunning()
         && Objects.equals(StringsKt.trim(inventoryOpened.getInventory().getText()).toString(), "Upgrade Signal Strength")) {
         BeaconTunerSolver.FunctionHolder functionHolder = new BeaconTunerSolver.FunctionHolder(
            ((kotlin.jvm.functions.Function0) () -> SignalEnhancerSolverFeature.computeTimestamp((SignalEnhancerSolverFeature)(this))), ((kotlin.jvm.functions.Function1) boolVal -> SignalEnhancerSolverFeature.resolveSignalEnhancer(((java.lang.Boolean) boolVal).booleanValue())), ((kotlin.jvm.functions.Function1) str -> SignalEnhancerSolverFeature.onLabel((java.lang.String) str))
         );
         if (BeaconTunerSolver.INSTANCE.canHandleLabel(inventoryOpened.getInventory().getText(), inventoryOpened.getInventory().getCount(), functionHolder)) {
            NebulaChatLogger.processText("Signal Enhancer Solver", "Playing Upgrade Signal Strength");
         }
      }
   }




   public static final boolean isInactive() {
      return !INSTANCE.getEnabled();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return execute;
   }








   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }




   public static final Unit resolveSignalEnhancer(boolean flag) {
      NebulaChatLogger.logText("Signal Enhancer Solver", "Upgrade Signal Strength closed" + (flag ? " with both signals in time" : ""));
      return Unit.INSTANCE;
   }

   private MinMaxValue getClickDelay() {
      return (MinMaxValue)clickDelaySetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }

   private long getTimestamp() {
      return BeaconTunerSolver.INSTANCE.computeTimestamp(this.getClickDelay());
   }



}
