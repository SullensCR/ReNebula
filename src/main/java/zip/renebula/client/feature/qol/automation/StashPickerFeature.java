package zip.renebula.client.feature.qol.automation;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationKt;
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
import zip.renebula.client.core.TickScheduler;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.text.NebulaChatLogger;

public final class StashPickerFeature implements FeatureBase {
   public static final StashPickerFeature INSTANCE = new StashPickerFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(
            StashPickerFeature.class, "keybind", "getKeybind()Lzip/renebula/client/config/setting/Keybind;", 0
         )
      };
   public static final SettingCategory stashPickerCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Stash Picker", null, 2, null);
   public static final KeybindSetting toggleStashPickerSetting = FeatureBase.keybindSettingWithDefaults(
      INSTANCE, InputConstants.UNKNOWN, "Toggle Stash Picker", null, ((kotlin.jvm.functions.Function1) boolVal -> StashPickerFeature.resolveEnabled(((java.lang.Boolean) boolVal).booleanValue())), null, null, 52, null
   );
   public static boolean active;
   public static final CooldownTimer TIMEOUT_DURATION = new CooldownTimer(DurationKt.toDuration(2137, DurationUnit.MILLISECONDS));

   public static final Unit resolveEnabled(boolean flag) {
      if (flag) {
         INSTANCE.updateActive();
      }

      return Unit.INSTANCE;
   }

   public static final void updateStashPicker() {
      SkyBlockMenuHelper.INSTANCE.updateBlockMenu();
   }

   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (active && MinecraftAccessor.getPlayer() != null && MinecraftAccessor.getLevel() != null) {
         String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
         if (str.startsWith("You picked up all items from your material stash!")
            || str.startsWith("Your stash isn't holding any items or materials!")
            || str.startsWith("Couldn't unstash your material stash!")) {
            this.updateStashPickerSecondary();
         }
      }
   }

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (active && MinecraftAccessor.getInstance().gui.screen() == null && TIMEOUT_DURATION.hasElapsed(true)) {
         NebulaChatLogger.valueWithDefaults("/pickupstash", false, 2, null);
      }
   }


   private void updateStashPickerSecondary() {
      if (active) {
         active = false;
         NebulaChatLogger.processTextSecondary("Stash Picker", "Disabled");
      }
   }




   private void updateStashPickerAlt() {
      if (MinecraftAccessor.getPlayer() != null && MinecraftAccessor.getLevel() != null) {
         active = true;
         NebulaChatLogger.processTextAlternate("Stash Picker", "Enabled");
         NebulaRuntime.processCompletionCallbackSecondary(((Runnable) StashPickerFeature::updateStashPicker));
         TickScheduler.COMPANION.getPostTickScheduler().scheduleDelayed(5, ((kotlin.jvm.functions.Function0) StashPickerFeature::resolvePickupstash));
      }
   }

   public final void updateActive() {
      if (active) {
         this.updateStashPickerSecondary();
      } else {
         this.updateStashPickerAlt();
      }
   }


   public static final Unit resolvePickupstash() {
      if (!active) {
         return Unit.INSTANCE;
      } else {
         NebulaChatLogger.valueWithDefaults("/pickupstash", false, 2, null);
         TIMEOUT_DURATION.reset();
         return Unit.INSTANCE;
      }
   }

   @Override
   public SettingCategory getSettingCategory() {
      return stashPickerCategory;
   }











   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      this.updateStashPickerSecondary();
   }

}
