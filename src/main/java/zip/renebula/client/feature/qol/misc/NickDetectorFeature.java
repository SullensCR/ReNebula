package zip.renebula.client.feature.qol.misc;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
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
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.text.NebulaChatLogger;
public final class NickDetectorFeature implements FeatureBase {
   public static final NickDetectorFeature INSTANCE = new NickDetectorFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(NickDetectorFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory nickDetectorCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Nick Detector", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Nick Detector", "Prints a chat message when a nicked player is found in your lobby", null, null, 24, null
   );
   public static final Set trackedSet = new LinkedHashSet();

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (this.getEnabled()) {
         LocalPlayer player = MinecraftAccessor.getPlayer();
         if (player != null) {
            LocalPlayer player2 = player;
            ClientLevel level = MinecraftAccessor.getLevel();
            if (level != null) {
               List list = level.players();
               if (list != null) {
                  for (AbstractClientPlayer abstractClientPlayer : ((Iterable<AbstractClientPlayer>)(list))) {
                     if (!Objects.equals(abstractClientPlayer, player2) && MobHeadTextureUtil.matchesPlayer(abstractClientPlayer) && trackedSet.add(abstractClientPlayer.getUUID())) {
                        NebulaChatLogger.processText("Nick Detector", abstractClientPlayer.getName().getString() + " is nicked!");
                     }
                  }

                  return;
               }
            }
         }
      }
   }





   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return nickDetectorCategory;
   }


   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      trackedSet.clear();
   }










}
