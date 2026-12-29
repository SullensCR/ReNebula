package zip.renebula.client.feature.dungeonutils.qol;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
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
import zip.renebula.client.event.InputEvents.ClickInteractionEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.MovementController;

public final class BonzoHelperFeature implements FeatureBase {
   public static final BonzoHelperFeature INSTANCE = new BonzoHelperFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(BonzoHelperFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(BonzoHelperFeature.class, "releaseTicks", "getReleaseTicks()Ljava/lang/Number;", 0)
      };
   public static final SettingCategory bonzoHelperCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "Bonzo Helper", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE,
      false,
      "Enable Bonzo Helper",
      "Briefly releases movement keys when right clicking with a Bonzo's Staff while on the ground.",
      null,
      ((kotlin.jvm.functions.Function1) boolVal -> BonzoHelperFeature.resolveEnabled(((java.lang.Boolean) boolVal).booleanValue())),
      8,
      null
   );
   public static final SliderSetting releaseTicksSetting = FeatureBase.numberSettingWithDefaults(
      INSTANCE,
      1,
      "Release Ticks",
      "How many ticks to release movement keys for each Bonzo's Staff use.",
      1,
      5,
      0,
      null,
      ((kotlin.jvm.functions.Function0) BonzoHelperFeature::shouldBonzoReady),
      null,
      352,
      null
   );
   public static int count;

   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      this.updateCount();
   }





   private Number getReleaseTicks() {
      return (Number)releaseTicksSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }

   public static final boolean shouldBonzoReady() {
      return !INSTANCE.getEnabled();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return bonzoHelperCategory;
   }











   @Subscribe(
      priority = Integer.MIN_VALUE
   )
   public final void onStartUseItem(ClickInteractionEvent.StartUseItem startUseItem) {
      if (!startUseItem.isCancelled() && this.getEnabled()) {
         LocalPlayer player = MinecraftAccessor.getPlayer();
         if (player != null) {
            LocalPlayer player2 = player;
            if (player2.onGround()
               && SkyBlockItemUtils.resolveText(player2.getMainHandItem()).contains("BONZO_STAFF")) {
               count = RangesKt.coerceIn(this.getReleaseTicks().intValue(), 1, 5);
               MovementController.OverrideClientInput.INSTANCE.stopAllMovement();
            }
         }
      }
   }

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   @Subscribe(
      priority = Integer.MIN_VALUE
   )
   public final void onStart(ClientTickEvent.Start start) {
      if (count != 0) {
         if (!this.getEnabled()) {
            this.updateCount();
         } else {
            MovementController.OverrideClientInput.INSTANCE.stopAllMovement();
         }
      }
   }

   public static final Unit resolveEnabled(boolean flag) {
      if (!flag) {
         INSTANCE.updateCount();
      }

      return Unit.INSTANCE;
   }

   public final void updateCount() {
      if (count != 0) {
         count = 0;
         MovementController.OverrideClientInput.INSTANCE.clearAllOverrides();
      }
   }


   @Subscribe
   public final void onEnd(ClientTickEvent.End end) {
      if (count != 0) {
         if (count == 1) {
            this.updateCount();
         } else {
            int idx = count;
            count = idx + -1;
         }
      }
   }
}
