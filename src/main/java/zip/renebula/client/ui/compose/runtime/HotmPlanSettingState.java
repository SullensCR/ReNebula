package zip.renebula.client.ui.compose.runtime;

import zip.renebula.client.config.setting.CustomPlanSetting;
import zip.renebula.client.config.setting.SettingUiState;


public final class HotmPlanSettingState extends SettingUiState {
   public static final int COMPOSE_STABILITY = 8;

   public HotmPlanSettingState(CustomPlanSetting customPlanSetting) {
      super(customPlanSetting, null);
   }
}
