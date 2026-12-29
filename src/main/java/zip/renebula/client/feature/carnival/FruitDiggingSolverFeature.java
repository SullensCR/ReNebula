package zip.renebula.client.feature.carnival;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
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
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.WorldEvents.BlockUpdateEvent;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.PacketEvents.PacketEvent;
import zip.renebula.client.event.PacketEvents.PacketProcessEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.CarnivalModule;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;

public final class FruitDiggingSolverFeature implements FeatureBase {
   public static final FruitDiggingSolverFeature INSTANCE = new FruitDiggingSolverFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(FruitDiggingSolverFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory fruitDiggingSolverCategory = ConfigManager.getOrCreateCategoryWithDefaults(CarnivalModule.INSTANCE.getConfigManager(), "Fruit Digging Solver", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE,
      false,
      "Fruit Digging Solver",
      "While you play Fruit Digging yourself, marks the cell to dig next with the shovel mode to use, and shows the clues over the board.",
      null,
      null,
      24,
      null
   );
   public static boolean solverActive;

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      boolean flag;
      label20: {
         if (this.getEnabled() && MacroLifecycleManager.INSTANCE.getActiveMacro() != CarnivalMacroFeature.INSTANCE) {
            String[] strs = new String[]{FruitDiggingGame.INSTANCE.getStartChatTrigger()};
            if (SkyBlockMenuHelper.INSTANCE.resolveCount(strs) != null) {
               flag = true;
               break label20;
            }
         }

         flag = false;
      }

      boolean matched = flag;
      if (!matched) {
         this.deactivateSolver();
      } else {
         solverActive = true;
         FruitDiggingGame.INSTANCE.tickSolverOnly();
      }
   }

   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (solverActive) {
         FruitDiggingGame.INSTANCE.onChatMessage(receive);
      }
   }

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   @Subscribe
   public final void onPre(PacketProcessEvent.Pre pre) {
      if (solverActive) {
         FruitDiggingGame.INSTANCE.onPacketReceive(pre);
      }
   }

   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      this.deactivateSolver();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return fruitDiggingSolverCategory;
   }











   @Subscribe
   public final void onRender3DEvent(Render3DEvent render3DEvent) {
      if (solverActive) {
         FruitDiggingGame.INSTANCE.onRenderWorld(render3DEvent);
      }
   }

   private void deactivateSolver() {
      if (solverActive) {
         FruitDiggingGame.INSTANCE.onGameStop();
      }

      solverActive = false;
   }

   @Subscribe
   public final void onSend(PacketEvent.Send send) {
      if (solverActive) {
         FruitDiggingGame.INSTANCE.onClientTick(send);
      }
   }

   @Subscribe
   public final void onChanged(BlockUpdateEvent.Changed changed) {
      if (solverActive) {
         FruitDiggingGame.INSTANCE.onBlockUpdate(changed);
      }
   }

}
