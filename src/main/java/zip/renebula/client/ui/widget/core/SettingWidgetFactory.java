package zip.renebula.client.ui.widget.core;

import androidx.compose.runtime.Composer;
import kotlin.NoWhenBranchMatchedException;
import zip.renebula.client.config.ConfigManager;
import zip.renebula.client.config.setting.ActionSetting;
import zip.renebula.client.config.setting.BannerSetting;
import zip.renebula.client.config.setting.ColorSetting;
import zip.renebula.client.config.setting.CustomPlanSetting;
import zip.renebula.client.config.setting.DropdownSetting;
import zip.renebula.client.config.setting.GridIntArraySetting;
import zip.renebula.client.config.setting.ItemFilterSetting;
import zip.renebula.client.config.setting.KeybindSetting;
import zip.renebula.client.config.setting.MultiSelectSetting;
import zip.renebula.client.config.setting.OrderableMultiSelectSetting;
import zip.renebula.client.config.setting.PriorityListSettingState;
import zip.renebula.client.config.setting.RangeSliderSetting;
import zip.renebula.client.config.setting.RouteOptionSetting;
import zip.renebula.client.config.setting.Setting;
import zip.renebula.client.config.setting.SettingUiState;
import zip.renebula.client.config.setting.SliderSetting;
import zip.renebula.client.config.setting.StringListSetting;
import zip.renebula.client.config.setting.TextSetting;
import zip.renebula.client.config.setting.ToggleSetting;
import zip.renebula.client.feature.mining.mineshaft.plan.MineshaftPriorityOrderSetting;
import zip.renebula.client.ui.compose.runtime.BooleanSettingState;
import zip.renebula.client.ui.compose.runtime.HotmPlanSettingState;
import zip.renebula.client.ui.compose.runtime.InfoSettingState;
import zip.renebula.client.ui.compose.runtime.MultiSelectSettingState;
import zip.renebula.client.ui.compose.runtime.SelectorSettingState;

import zip.renebula.client.util.kotlin.ComposeStateUtils;
import zip.renebula.client.ui.widget.input.ColorSettingDescriptor;
import zip.renebula.client.ui.widget.input.KeybindSettingState;
import zip.renebula.client.ui.widget.surface.BannerSettingState;
public final class SettingWidgetFactory {
   public static final SettingUiState createWidgetModel(Setting setting) {
      return switch ((Object) (setting)) {
         case zip.renebula.client.config.setting.ToggleSetting _ -> (SettingUiState)(new BooleanSettingState((ToggleSetting)setting));
         case zip.renebula.client.config.setting.SliderSetting _ -> (SettingUiState)(new DurationSettingDescriptor((SliderSetting)setting));
         case zip.renebula.client.config.setting.RangeSliderSetting _ -> (SettingUiState)(new NumberRangeSettingDescriptor((RangeSliderSetting)setting));
         case zip.renebula.client.config.setting.RouteOptionSetting _ -> (SettingUiState)(new RouteSettingDescriptor((RouteOptionSetting)setting));
         case zip.renebula.client.config.setting.TextSetting _ -> (SettingUiState)(new StringSettingState((TextSetting)setting));
         case zip.renebula.client.config.setting.StringListSetting _ -> (SettingUiState)(new StringListSettingState((StringListSetting)setting));
         case zip.renebula.client.config.setting.CustomPlanSetting _ -> (SettingUiState)(new HotmPlanSettingState((CustomPlanSetting)setting));
         case zip.renebula.client.config.setting.ItemFilterSetting _ -> (SettingUiState)(new ForgeSetupSettingState((ItemFilterSetting)setting));
         case zip.renebula.client.config.setting.DropdownSetting _ -> (SettingUiState)(new SelectorSettingState((DropdownSetting)setting));
         case zip.renebula.client.config.setting.OrderableMultiSelectSetting _ -> (SettingUiState)(new MultiSelectSettingState((OrderableMultiSelectSetting)setting));
         case zip.renebula.client.config.setting.MultiSelectSetting _ -> (SettingUiState)(new PriorityListSettingState((MultiSelectSetting)setting));
         case zip.renebula.client.config.setting.GridIntArraySetting _ -> (SettingUiState)(new GridSettingDescriptor((GridIntArraySetting)setting));
         case zip.renebula.client.feature.mining.mineshaft.plan.MineshaftPriorityOrderSetting _ -> (SettingUiState)(new SlotListSettingState((MineshaftPriorityOrderSetting)setting));
         case zip.renebula.client.config.setting.KeybindSetting _ -> (SettingUiState)(new KeybindSettingState((KeybindSetting)setting));
         case zip.renebula.client.config.setting.ColorSetting _ -> (SettingUiState)(new ColorSettingDescriptor((ColorSetting)setting));
         case zip.renebula.client.config.setting.ActionSetting _ -> (SettingUiState)(new InfoSettingState((ActionSetting)setting));
         case zip.renebula.client.config.setting.BannerSetting _ -> (SettingUiState)(new BannerSettingState((BannerSetting)setting));
         case null, default -> throw new NoWhenBranchMatchedException();
      };
   }

   public static final SettingChangeTracker rememberModuleSettingsState(ConfigManager configManager, Composer composer, int idx) {
      boolean flag = (idx & 14 ^ 6) > 4 && composer.changed(configManager) || (idx & 6) == 4;
      Object remembered = ComposeStateUtils.remember(composer, flag, () -> new SettingChangeTracker(configManager));

      return (SettingChangeTracker)remembered;
   }
}
