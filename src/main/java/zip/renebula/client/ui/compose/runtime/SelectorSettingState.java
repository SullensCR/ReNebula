package zip.renebula.client.ui.compose.runtime;

import zip.renebula.client.config.setting.DropdownSetting;
import zip.renebula.client.config.setting.SettingUiState;


public final class SelectorSettingState extends SettingUiState {
   public static final int COMPOSE_STABILITY = 8;

   public SelectorSettingState(DropdownSetting dropdownSetting) {
      super(dropdownSetting, null);
   }

   public final String[] getOptions() {
      return ((DropdownSetting)this.getSetting()).getText();
   }
}
