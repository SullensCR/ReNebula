package zip.renebula.client.feature.qol.automation;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.Iterator;
import java.util.List;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.MutablePropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.StringsKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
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
import zip.renebula.client.event.InventoryEvents.InventoryEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.npc.SkyBlockWikiNpcLookup;
import zip.renebula.client.util.math.CooldownTimer;

import zip.renebula.client.ui.compose.facade.KotlinStdlib;
public final class MinionsFeature implements FeatureBase {
   public static final MinionsFeature INSTANCE = new MinionsFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new MutablePropertyReference1Impl(MinionsFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory minionsCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Minions", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Enable Minion Money Collector", null, null, null, 28, null
   );
   public static boolean active;
   public static final CooldownTimer TIMEOUT_DURATION = new CooldownTimer(DurationKt.toDuration(200, DurationUnit.MILLISECONDS));

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (this.getEnabled() && active && this.shouldMinionsReady() && CooldownTimer.hasElapsedWithDefaults(TIMEOUT_DURATION, false, 1, null)) {
         SkyBlockMenuHelper.INSTANCE.updateCountAlt(28, ClickAction.PRIMARY, ContainerInput.PICKUP);
         active = false;
      }
   }

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }


   private boolean shouldMinionsReady() {
      String textAlt = SkyBlockMenuHelper.INSTANCE.getTextAlt();
      if (textAlt != null) {
         CharSequence str = textAlt;
         String[] strs = new String[]{" "};
         List list = KotlinStdlib.splitStrings(str, strs, false, 0, 6);
         if (list != null) {
            String orNull = (String)CollectionsKt.getOrNull(list, list.size() - 2);
            if (orNull != null) {
               return orNull.equals("Minion");
            }
         }
      }

      return false;
   }





   @Override
   public SettingCategory getSettingCategory() {
      return minionsCategory;
   }











   @Subscribe
   public final void onInventoryClosed(InventoryEvent.InventoryClosed inventoryClosed) {
      active = false;
   }

   @Subscribe
   public final void onInventoryOpened(InventoryEvent.InventoryOpened inventoryOpened) {
      active = false;
      if (this.getEnabled() && this.shouldMinionsReady()) {
         Object stack = inventoryOpened.getInventory().getLookupMap().get(28);
         if (stack != null) {
            ItemStack stack2 = ((ItemStack) stack);
            if (stack2.getHoverName().getString().contains("Hopper")) {
               List list = SkyBlockItemUtils.resolveItems(stack2);
               Iterable iterable = list;
               Iterator it = iterable.iterator();

               stack = null;
               while (it.hasNext()) {
                     Object obj = it.next();
                     String str = (String)obj;
                     if (!str.contains("Held Coins: ")) {
                        continue;
                     }

                     stack = obj;
                     break;
                  }

               Object text = (stack);
               if ((java.lang.String)(stack) != null) {
                  String text2 = NebulaRuntime.parseTextSecondary(((String) text));
                  if (text2 != null) {
                     String trimmed = StringsKt.removePrefix(text2, "Held Coins: ");
                     if (trimmed != null) {
                        String text3 = StringsKt.trim(trimmed).toString();
                        if (text3 != null) {
                           String text4 = text3.replace(",", "");
                           if (text4 != null) {
                              double value = Double.parseDouble(text4);
                              if (value == 0.0) {
                                 return;
                              }

                              TIMEOUT_DURATION.reset();
                              active = true;
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

}
