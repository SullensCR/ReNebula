package zip.renebula.client.ui.widget.input;

import zip.renebula.client.config.setting.KeybindSetting;
import zip.renebula.client.config.setting.SettingUiState;


public final class KeybindSettingState extends SettingUiState {
   public static final int COMPOSE_STABILITY = 8;

   public KeybindSettingState(KeybindSetting keybindSetting) {
      super(keybindSetting, null);
   }
}
