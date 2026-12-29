package zip.renebula.client.feature.rift.navigation;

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
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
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
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.ScreenOpenEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.skills.RiftModule;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.player.MinecraftAccessor;
public final class HackingFeature implements FeatureBase {
   public static final HackingFeature INSTANCE = new HackingFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(HackingFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory hackingCategory = ConfigManager.getOrCreateCategoryWithDefaults(RiftModule.INSTANCE.getConfigManager(), "Hacking", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Hacking Solver", "Auto-solves the Hacking puzzle GUI", null, null, 24, null
   );
   public static final Boolean[] flagArray;


   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   @Override
   public SettingCategory getSettingCategory() {
      return hackingCategory;
   }











   static {
int idx = 0;

      Boolean[] boolVals;
      for (boolVals = new Boolean[5]; idx < 5; idx++) {
         boolVals[idx] = false;
      }

      flagArray = boolVals;
   }

   @Subscribe
   public final void onScreenOpenEvent(ScreenOpenEvent screenOpenEvent) {
      KotlinReflectBridge.ArraysKt_fill$default(flagArray, false, 0, 0, 6, null);
   }


   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (this.getEnabled()) {
         if (SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.THE_RIFT) {
            if (MinecraftAccessor.getInstance().gui.screen() != null) {
               Boolean[] boolVals = flagArray;
               int idx = 0;
               int length = boolVals.length;

               boolean flag;
               flag = true;
               for (; idx < length; idx++) {

                  Boolean boolVal = boolVals[idx];
                  boolean matched = boolVal;
                  if (!matched) {
                     flag = false;
                     break;
                  }

                  }

               if (!flag) {
                  String textAlt = SkyBlockMenuHelper.INSTANCE.getTextAlt();
                  if (textAlt != null) {
                     String str = textAlt;
                     if (StringsKt.contains(str, "Hacking", true)) {
                        AbstractContainerMenu containerMenu = MinecraftAccessor.getPlayer().containerMenu;
                        NonNullList slots = containerMenu.slots;
                        length = 2;

                        while (true) {
                           label85: {
                              if (length < 7) {
                                 if (flagArray[length - 2]) {
                                    break label85;
                                 }

                                 Slot slot = (Slot)slots.get(length);
                                 if (slot.getItem().isEmpty() || !Objects.equals(slot.getItem().getItem(), Items.PLAYER_HEAD)) {
                                    return;
                                 }

                                 Integer parsedInt = StringsKt.toIntOrNull(NebulaRuntime.parseTextSecondary(slot.getItem().getHoverName().getString()));
                                 if (parsedInt == null) {
                                    return;
                                 }

                                 int index = parsedInt;
                                 int index2 = 9 + 9 * (length - 2) + length;
                                 Slot slot2 = (Slot)slots.get(index2);
                                 if (slot2.getItem().isEmpty() || !Objects.equals(slot2.getItem().getItem(), Items.PLAYER_HEAD)) {
                                    break label85;
                                 }

                                 Integer parsedInt2 = StringsKt.toIntOrNull(NebulaRuntime.parseTextSecondary(slot2.getItem().getHoverName().getString()));
                                 if (parsedInt2 == null) {
                                    break label85;
                                 }

                                 int index3 = parsedInt2;
                                 if (index != index3) {
                                    break label85;
                                 }

                                 SkyBlockMenuHelper.invokeWithDefaults(SkyBlockMenuHelper.INSTANCE, slot2.index, 0, null, 4, null);
                                 flagArray[length - 2] = true;
                              }

                              return;
                           }

                           length++;
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
