package zip.renebula.client.feature.dungeonutils.qol;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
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
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;
import zip.renebula.client.ui.hud.overlay.ScreenTitleManager;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;

import zip.renebula.client.feature.dungeonutils.map.DungeonScannerFeature;
import zip.renebula.client.feature.dungeonutils.room.DungeonBossPhaseTracker;
import zip.renebula.client.feature.dungeonutils.room.DungeonPlayer;
public final class UltimateNotificationsFeature implements FeatureBase {
   public static final UltimateNotificationsFeature INSTANCE = new UltimateNotificationsFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(UltimateNotificationsFeature.class, "showNotification", "getShowNotification()Z", 0),
         new PropertyReference1Impl(UltimateNotificationsFeature.class, "textSize", "getTextSize()Ljava/lang/Number;", 0),
         new PropertyReference1Impl(UltimateNotificationsFeature.class, "autoUseUltimate", "getAutoUseUltimate()Z", 0)
      };
   public static final SettingCategory ultimateNotificationsCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "Ultimate Notifications", null, 2, null);
   public static final ToggleSetting showNotificationSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Tank/Healer Ultimate Notification", null, null, ((kotlin.jvm.functions.Function1) boolVal -> UltimateNotificationsFeature.resolveEnabled(((java.lang.Boolean) boolVal).booleanValue())), 12, null
   );
   public static final SliderSetting textSizeSetting = FeatureBase.numberSettingWithDefaults(
      INSTANCE, 1.0, "Title Text Size", null, 0.5, 5.0, 1, null, ((kotlin.jvm.functions.Function0) UltimateNotificationsFeature::shouldNotificationsReady), null, 324, null
   );
   public static final ToggleSetting autoUseUltimateSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Tank/Healer Auto Use Ultimate", null, null, null, 28, null
   );
   public static final Set entries;





   private Number getTextSize() {
      return (Number)textSizeSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }

   public static final boolean shouldNotificationsReady() {
      return !INSTANCE.getShowNotification();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return ultimateNotificationsCategory;
   }











   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if ((this.getShowNotification() || this.getAutoUseUltimate()) && DungeonBossPhaseTracker.INSTANCE.isActive() && DungeonBossPhaseTracker.INSTANCE.isSecondaryActive()) {
         DungeonPlayer.ArcherKind archerKind = this.resolveEntry();
         if (archerKind != null) {
            DungeonPlayer.ArcherKind archerKind2 = archerKind;

            String str = switch (archerKind2) {
               case Tank -> "Ultimate!";
               case Healer -> "Wish!";
               default -> null;
            };
            if (str != null) {
               String text = str;
               String text2 = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
               if (entries.contains(text2)) {
                  if (this.getShowNotification()) {
                     ScreenTitleManager.showTitleDefault(
                        ScreenTitleManager.INSTANCE, this, text, ScreenTitleManager.TitlePosition.ABOVE, 40, this.getTextSize().floatValue(), 0, false, null, 224, null
                     );
                     LocalPlayer player = MinecraftAccessor.getPlayer();
                     if (player != null) {
                        player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 2.0F, 0.5F);
                     }
                  }

                  if (this.getAutoUseUltimate()
                     && MinecraftAccessor.getInstance().gui.screen() == null
                     && MinecraftAccessor.getInstance().gui.overlay() == null) {
                     InputController.INSTANCE.clickKey(MinecraftAccessor.getInstance().options.keyDrop);
                  }
               }
            }
         }
      }
   }

   static {
String[] strs = new String[]{
         "\u26a0 Maxor is enraged! \u26a0",
         "[BOSS] Sadan: My giants! Unleashed!",
         "[BOSS] Goldor: You have done it, you destroyed the factory...",
         "[BOSS] Goldor: You have done it, you destroyed the factory\u2026"
      };
      entries = SetsKt.setOf(strs);
   }

   private boolean getShowNotification() {
      return (Boolean)showNotificationSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   private boolean getAutoUseUltimate() {
      return (Boolean)autoUseUltimateSetting.getValueDelegate(this, DELEGATED_PROPERTIES[2]);
   }

   private DungeonPlayer.ArcherKind resolveEntry() {
      DungeonPlayer dungeonPlayer = DungeonScannerFeature.INSTANCE.getDungeonPlayer();
      return dungeonPlayer != null ? dungeonPlayer.getEntry() : null;
   }

   public static final Unit resolveEnabled(boolean flag) {
      if (!flag) {
         ScreenTitleManager.INSTANCE.removeTitle(INSTANCE);
      }

      return Unit.INSTANCE;
   }


   
}
