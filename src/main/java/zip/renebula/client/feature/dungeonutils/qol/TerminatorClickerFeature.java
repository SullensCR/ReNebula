package zip.renebula.client.feature.dungeonutils.qol;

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
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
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
import zip.renebula.client.event.InputEvents.HandleKeybindsEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;
public final class TerminatorClickerFeature implements FeatureBase {
   public static final TerminatorClickerFeature INSTANCE = new TerminatorClickerFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(TerminatorClickerFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(
            TerminatorClickerFeature.class, "cps", "getCps()Lzip/renebula/client/config/setting/MinMaxValue;", 0
         )
      };
   public static final SettingCategory terminatorClickerCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "Terminator Clicker", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Terminator Clicker", "Left clicks while holding a Terminator and right click.", null, null, 24, null
   );
   public static final RangeSliderSetting cpsSetting = FeatureBase.minMaxSettingWithDefaults(INSTANCE, 10, 14, "CPS", null, 1, 20, 0, null, null, 456, null);
   public static final InputController.CpsClicker entry = new InputController.CpsClicker(0, 0);

   private boolean shouldClickerReady() {
      if (this.getEnabled() && !MacroLifecycleManager.INSTANCE.hasState() && MinecraftAccessor.getInstance().gui.screen() == null) {
         if (!InputController.INSTANCE.isMappingPhysicallyDown(MinecraftAccessor.getInstance().options.keyUse)) {
            return false;
         } else {
            LocalPlayer player = MinecraftAccessor.getPlayer();
            if (player != null) {
               ItemStack mainHandItem = player.getMainHandItem();
               if (mainHandItem != null) {
                  return Objects.equals(SkyBlockItemUtils.resolveText(mainHandItem), "TERMINATOR");
               }
            }

            return Objects.equals(null, "TERMINATOR");
         }
      } else {
         return false;
      }
   }


   private MinMaxValue getCps() {
      return (MinMaxValue)cpsSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }





   @Override
   public SettingCategory getSettingCategory() {
      return terminatorClickerCategory;
   }











   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   @Subscribe
   public final void onPre(HandleKeybindsEvent.Pre pre) {
      if (!this.shouldClickerReady()) {
         entry.reset();
      } else {
         entry.setMinCps((int)this.getCps().getMin());
         entry.setMaxCps((int)this.getCps().getMax());
         entry.tickLeftClick();
      }
   }

}
