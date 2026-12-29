package zip.renebula.client.feature.qol.automation;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.StringsKt;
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
import zip.renebula.client.event.InventoryEvents.InventoryEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.skyblock.npc.SkyBlockWikiNpcLookup;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.text.NebulaChatLogger;

public final class AutoAuctionHouseOpenerFeature implements FeatureBase {
   public static final AutoAuctionHouseOpenerFeature INSTANCE = new AutoAuctionHouseOpenerFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(AutoAuctionHouseOpenerFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory autoAuctionHouseOpenerCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Auto Auction House Opener", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Auto AH Opener", "Auto reopen ah when you purchase an expired/sold item from the auction house.", null, null, 24, null
   );
   public static String TEXT = "";

   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (this.getEnabled() && MinecraftAccessor.getPlayer() != null && TEXT.length() != 0) {
         String str = StringsKt.trim(NebulaRuntime.parseTextSecondary(receive.getMessage().getString())).toString();
         if (str.contains("There was an error with the auction house!")
            && str.contains("AUCTION_EXPIRED_OR_NOT_FOUND")) {
            NebulaChatLogger.logText("Auction expired or not found, reopening AH for item: " + TEXT);
            TickScheduler.COMPANION.getPostTickScheduler().scheduleDelayed(0, ((kotlin.jvm.functions.Function0) AutoAuctionHouseOpenerFeature::resolveAhs));
         }
      }
   }






   @Subscribe
   public final void onInventoryOpened(InventoryEvent.InventoryOpened inventoryOpened) {
      String str = NebulaRuntime.parseTextSecondary(inventoryOpened.getInventory().getText());
      CharSequence text = str;
      String[] strs = new String[]{"BIN Auction View", "Confirm Purchase"};
      if (!NebulaRuntime.valueWithDefaults(text, strs, false, 2, null)) {
         TEXT = str.startsWith("Auctions: \"")
            ? StringsKt.removeSuffix(StringsKt.removePrefix(str, "Auctions: \""), "\"")
            : "";
      }
   }

   @Override
   public SettingCategory getSettingCategory() {
      return autoAuctionHouseOpenerCategory;
   }











   public static final Unit resolveAhs() {
      NebulaChatLogger.valueWithDefaults("/ahs " + TEXT, false, 2, null);
      return Unit.INSTANCE;
   }

   public final boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

}
