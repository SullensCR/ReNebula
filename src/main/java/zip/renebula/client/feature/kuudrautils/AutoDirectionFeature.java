package zip.renebula.client.feature.kuudrautils;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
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
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.combat.KuudraUtilsModule;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.rotation.core.ViewAim;
import zip.renebula.client.util.text.NebulaChatLogger;

public final class AutoDirectionFeature implements FeatureBase {
   public static final AutoDirectionFeature INSTANCE = new AutoDirectionFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new PropertyReference1Impl(AutoDirectionFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(AutoDirectionFeature.class, "rotationSpeed", "getRotationSpeed()Ljava/lang/Number;", 0)
      };
   public static final SettingCategory autoDirectionCategory = ConfigManager.getOrCreateCategoryWithDefaults(KuudraUtilsModule.INSTANCE.getConfigManager(), "Auto Direction", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Auto Direction in DPS Area", null, null, null, 28, null
   );
   public static final SliderSetting rotationSpeedSetting = FeatureBase.numberSettingWithDefaults(
      INSTANCE,
      0.6,
      "Rotation Speed",
      "The speed at which you rotate towards Kuudra after teleporting to the DPS area.",
      0.1,
      2.0,
      1,
      null,
      null,
      null,
      448,
      null
   );
   public static boolean active;

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (SkyBlockProfileTracker.INSTANCE.getEntry() != SkyBlockProfileTracker.Stage.KUUDRAS_HOLLOW) {
         active = false;
      } else if (this.getEnabled() && MinecraftAccessor.getPlayer() != null && MinecraftAccessor.getLevel() != null && active) {
         if (!(MinecraftAccessor.getPlayer().getY() <= 5.9) && !(MinecraftAccessor.getPlayer().getY() >= 6.1)) {
            double x = MinecraftAccessor.getPlayer().getX();
            double z = MinecraftAccessor.getPlayer().getZ();
            double y = MinecraftAccessor.getPlayer().getY();
            double value = x;
            NebulaChatLogger.processText("Auto Direction", "Teleported to DPS " + value + ", " + y + ", " + z);
            Sequence sequence = MobHeadTextureUtil.getSequence();
            MagmaCube magmaCube2 = (MagmaCube)SequencesKt.firstOrNull(
               SequencesKt.filter(SequencesKt.filter(sequence, AutoDirectionFeature.MagmaCubeFilter.INSTANCE), ((kotlin.jvm.functions.Function1) magmaCube -> AutoDirectionFeature.canMagmaCube((MagmaCube) magmaCube)))
            );
            if (magmaCube2 != null) {
               MagmaCube magmaCube3 = magmaCube2;
               double x2 = magmaCube3.getX();
               double z2 = magmaCube3.getZ();
               Float amount;
               if (x2 < -128.0) {
                  NebulaChatLogger.processText("Auto Direction", "Rotating to Right towards Kuudra");
                  amount = 90.0F;
               } else if (z2 > -84.0) {
                  NebulaChatLogger.processText("Auto Direction", "Rotating to Front towards Kuudra");
                  amount = 0.0F;
               } else if (x2 > -72.0) {
                  NebulaChatLogger.processText("Auto Direction", "Rotating to Left towards Kuudra");
                  amount = -90.0F;
               } else if (z2 < -132.0) {
                  NebulaChatLogger.processText("Auto Direction", "Rotating to Back towards Kuudra");
                  amount = 180.0F;
               } else {
                  NebulaChatLogger.processTextPrimary("Auto Direction", "Could not determine direction towards Kuudra.");
                  amount = null;
               }

               Float amount2 = amount;
               if (amount2 != null) {
                  RotationController.invokeWithDefaults(
                     RotationController.INSTANCE,
                     new ViewAim(new Rotation(amount2, 0.0F), 1.5F),
                     new AimSettings(this.getRotationSpeed().doubleValue(), false),
                     false,
                     4,
                     null
                  );
               }

               active = false;
            }
         }
      }
   }

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   public static final boolean canMagmaCube(MagmaCube magmaCube) {
      return magmaCube.getSize() >= 15 && magmaCube.getHealth() <= 100000.0F;
   }

   private Number getRotationSpeed() {
      return (Number)rotationSpeedSetting.getValueDelegate(this, DELEGATED_PROPERTIES[1]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return autoDirectionCategory;
   }











   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      active = false;
   }

   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (this.getEnabled()
         && MinecraftAccessor.getPlayer() != null
         && MinecraftAccessor.getLevel() != null
         && SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.KUUDRAS_HOLLOW) {
         String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
         if (str.contains("[NPC] Elle: POW! SURELY THAT'S IT! I don't think he has any more in him!")) {
            CharSequence text = str;
            int idx = 0;

            for (int i = 0; i < text.length(); i++) {
               char ch = text.charAt(i);
               if (ch == ':') {
                  idx++;
               }
            }

            if (idx == 1) {
               active = true;
            }
         }
      }
   }


   public static final class MagmaCubeFilter implements Function1 {
      public static final AutoDirectionFeature.MagmaCubeFilter INSTANCE = new AutoDirectionFeature.MagmaCubeFilter();

      public final Boolean canCubeFilter(Object obj) {
         return obj instanceof MagmaCube;
      }

      @Override
      public Object invoke(Object obj) {
         return this.canCubeFilter(obj);
      }
   }
}
