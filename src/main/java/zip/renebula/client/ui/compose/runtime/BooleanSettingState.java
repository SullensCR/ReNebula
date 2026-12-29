package zip.renebula.client.ui.compose.runtime;

import zip.renebula.client.config.setting.SettingUiState;
import zip.renebula.client.config.setting.ToggleSetting;


public final class BooleanSettingState extends SettingUiState {
   public static final int COMPOSE_STABILITY = 8;

   public BooleanSettingState(ToggleSetting toggleSetting) {
      super(toggleSetting, null);
   }
}
