package zip.renebula.client.ui.widget.core;

import zip.renebula.client.config.setting.ItemFilterSetting;
import zip.renebula.client.config.setting.SettingUiState;


public final class ForgeSetupSettingState extends SettingUiState {
   public static final int STABILITY_FLAGS = 8;

   public ForgeSetupSettingState(ItemFilterSetting itemFilterSetting) {
      super(itemFilterSetting, null);
   }
}
