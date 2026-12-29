package zip.renebula.client.feature.failsafes.reaction;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.random.Random;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.Clock.System;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlin.time.Instant;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import zip.renebula.client.config.ConfigManager;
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
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.DungeonAndMacroEvents.MacroLifecycleEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.farming.macro.JacobsContestTracker;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.MacroInterruptType;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.MiscModule;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.text.NebulaChatLogger;

import zip.renebula.client.ui.compose.facade.KotlinStdlib;
public final class MacroBreaksFeature implements FeatureBase {
   public static final MacroBreaksFeature INSTANCE = new MacroBreaksFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(MacroBreaksFeature.class, "macroBreaks", "getMacroBreaks()Z", 0),
         new PropertyReference1Impl(
            MacroBreaksFeature.class,
            "breakCooldown",
            "getBreakCooldown()Lzip/renebula/client/config/setting/MinMaxValue;",
            0
         ),
         new PropertyReference1Impl(
            MacroBreaksFeature.class, "breakTime", "getBreakTime()Lzip/renebula/client/config/setting/MinMaxValue;", 0
         )
      };
   public static final SettingCategory detectionMitigationCategory = ConfigManager.getOrCreateCategoryWithDefaults(MiscModule.INSTANCE.getConfigManager(), "Detection Mitigation", null, 2, null);
   public static final ToggleSetting macroBreaksSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, true, "Random Macro Breaks", "Pauses macros for a random amount of time every few minutes to avoid detection", null, null, 24, null
   );
   public static final RangeSliderSetting breakCooldownSetting = FeatureBase.minMaxSettingWithDefaults(
      INSTANCE, 4, 8, "Break Cooldown", "Cooldown between breaks, in minutes", 1, 15, 0, null, null, 448, null
   );
   public static final RangeSliderSetting breakTimeSetting = FeatureBase.minMaxSettingWithDefaults(
      INSTANCE, 3, 6, "Break Time", "Time of breaks, in seconds", 1, 15, 0, null, null, 448, null
   );
   public static Instant lastTriggeredAt = Instant.Companion.getDISTANT_PAST();
   public static Instant activeLastTriggeredAt = Instant.Companion.getDISTANT_PAST();





   private MinMaxValue getBreakCooldown() {
      return (MinMaxValue)breakCooldownSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return detectionMitigationCategory;
   }









   @Subscribe
   public final void onResumed(MacroLifecycleEvent.Resumed resumed) {
      lastTriggeredAt = Instant.Companion.getDISTANT_PAST();
      activeLastTriggeredAt = Instant.Companion.getDISTANT_PAST();
   }



   private boolean getMacroBreaks() {
      return (Boolean)macroBreaksSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   private MinMaxValue getBreakTime() {
      return (MinMaxValue)breakTimeSetting.getValueDelegate(this, DELEGATED_PROPERTIES[2]);
   }

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (this.getMacroBreaks() && MacroLifecycleManager.INSTANCE.hasState()) {
         Instant instant = System.INSTANCE.now();
         if (lastTriggeredAt.compareTo(Instant.Companion.getDISTANT_PAST()) <= 0 && activeLastTriggeredAt.compareTo(Instant.Companion.getDISTANT_PAST()) <= 0) {
            lastTriggeredAt = KotlinStdlib.instantPlus(instant, DurationKt.toDuration(
                  this.getBreakCooldown().getMin() + Random.Default.nextDouble() * (this.getBreakCooldown().getMax() - this.getBreakCooldown().getMin()),
                  DurationUnit.MINUTES
               ));
         } else if (lastTriggeredAt.compareTo(Instant.Companion.getDISTANT_PAST()) > 0
            && instant.compareTo(lastTriggeredAt) > 0
            && !MacroLifecycleManager.INSTANCE.getActiveMacro().isPaused()
            && MacroLifecycleManager.INSTANCE.getActiveMacro().shouldReturnBack()
            && !JacobsContestTracker.INSTANCE.hasState()) {
            NebulaChatLogger.logText("Taking a short break");
            MacroLifecycleManager.INSTANCE.getActiveMacro().pause(MacroInterruptType.BREAK);
            lastTriggeredAt = Instant.Companion.getDISTANT_PAST();
            activeLastTriggeredAt = KotlinStdlib.instantPlus(instant, DurationKt.toDuration(
                  this.getBreakTime().getMin() + Random.Default.nextDouble() * (this.getBreakTime().getMax() - this.getBreakTime().getMin()),
                  DurationUnit.SECONDS
               ));
         } else {
            label73: {
               if (activeLastTriggeredAt.compareTo(Instant.Companion.getDISTANT_PAST()) > 0) {
                  if (instant.compareTo(activeLastTriggeredAt) > 0) {
                     break label73;
                  }

                  LocalPlayer player = MinecraftAccessor.getPlayer();
                  if (player.getHealth() / player.getMaxHealth() < 0.5F) {
                     break label73;
                  }
               }

               return;
            }

            NebulaChatLogger.logText("Resuming macro after short break");
            MacroLifecycleManager.INSTANCE.getActiveMacro().unpause(MacroInterruptType.BREAK);
            activeLastTriggeredAt = Instant.Companion.getDISTANT_PAST();
         }
      }
   }

   @Subscribe
   public final void onPauseChanged(MacroLifecycleEvent.PauseChanged pauseChanged) {
      if (pauseChanged.getPreviousReason() == MacroInterruptType.BREAK) {
         NebulaChatLogger.logText("Break interrupted by " + pauseChanged.getNewReason().name() + ", treating it as finished");
         activeLastTriggeredAt = Instant.Companion.getDISTANT_PAST();
      }
   }

}
