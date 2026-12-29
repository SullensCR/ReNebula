package zip.renebula.client.feature.dungeonutils.qol;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import kotlin.Pair;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.MatchResult;
import kotlin.text.MatchResult.Destructured;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.Clock.System;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlin.time.Instant;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.Component;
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
import zip.renebula.client.module.dungeons.DungeonUtilsModule;
import zip.renebula.client.skyblock.party.SkyBlockPartyTracker;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.feature.dungeonutils.room.DungeonBossPhaseTracker;
public final class AutoRequeueFeature implements FeatureBase {
   public static final AutoRequeueFeature INSTANCE = new AutoRequeueFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(AutoRequeueFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory autoRequeueCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "Auto Requeue", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Enable Auto Requeue", "Requeues 3 seconds after the run ends when you're a party leader.", null, null, 24, null
   );
   public static final long TIMEOUT_DURATION = DurationKt.toDuration(3, DurationUnit.SECONDS);
   public static final Regex MATCH_PATTERN = new Regex("^Party > (?:\\[[^]]+] )?(\\w{1,16}): (.+)$");
   public static Instant instant;
   public static String text;






   @Override
   public SettingCategory getSettingCategory() {
      return autoRequeueCategory;
   }




   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }








   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (this.getEnabled() && DungeonBossPhaseTracker.INSTANCE.isActive()) {
         String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
         MatchResult match = MATCH_PATTERN.matchEntire(str);
         if (match != null) {
            Destructured destructured = match.getDestructured();
            String text2 = (String)destructured.getMatch().getGroupValues().get(1);
            String text3 = (String)destructured.getMatch().getGroupValues().get(2);
            if (StringsKt.startsWith(text3, "!dt", true)) {
               INSTANCE.updateText(text2);
            }
         } else if (this.canHandleComponent(receive.getMessage())) {
            if (text != null) {
               NebulaChatLogger.processText("Auto Requeue", "Not requeueing, " + text + " asked for downtime.");
            } else {
               instant = System.INSTANCE.now();
               SkyBlockPartyTracker.INSTANCE.updateSecondaryInstant();
            }
         }
      }
   }

   private void updateText(String str) {
      if (text == null) {
         text = str;
         instant = null;
         NebulaChatLogger.processText("Auto Requeue", "Skipping the requeue this run, " + str + " asked for downtime.");
      }
   }

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (instant != null) {
         Instant instant2 = instant;
         if (KotlinStdlib.durationCompare(KotlinStdlib.instantMinus(System.INSTANCE.now(), instant2), TIMEOUT_DURATION) >= 0) {
            instant = null;
            if (SkyBlockPartyTracker.INSTANCE.getInstant().compareTo(instant2) < 0) {
               NebulaChatLogger.processText("Auto Requeue", "Not requeueing, Hypixel didn't send the party.");
            } else if (SkyBlockPartyTracker.INSTANCE.isEntry()) {
               if (SkyBlockPartyTracker.INSTANCE.getEntriesList() != 5) {
                  NebulaChatLogger.processText("Auto Requeue", "Not requeueing, the party has " + SkyBlockPartyTracker.INSTANCE.getEntriesList() + "/5 players.");
               } else {
                  NebulaChatLogger.valueWithDefaults("/instancerequeue", false, 2, null);
               }
            }
         }
      }
   }

   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      instant = null;
      text = null;
   }

   private boolean canHandleComponent(Component component) {
      Iterable iterable = NebulaChatLogger.resolveItems(component);
      boolean flag;
      if (iterable instanceof Collection && ((Collection)iterable).isEmpty()) {
         flag = false;
      } else {
         for (Object item : iterable) {
            Pair pair = (Pair)item;
            ClickEvent clickEvent = (ClickEvent)pair.component2();
            if (Objects.equals(
               clickEvent instanceof RunCommand ? (clickEvent instanceof RunCommand ? (RunCommand)clickEvent : null).command() : null,
               "/instancerequeue"
            )) {
               return true;
            }
         }

         flag = false;
      }

      return flag;
   }

}
