package zip.renebula.client.feature.debug;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import kotlin.Pair;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.ClickEvent.CopyToClipboard;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent.ShowText;
import zip.renebula.client.NebulaClient;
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
import zip.renebula.client.module.dev.DebugModule;
import zip.renebula.client.util.text.ChatComponentBuilder;
import zip.renebula.client.util.text.NebulaChatLogger;

import net.minecraft.network.chat.HoverEvent;
public final class ChatClickDumperFeature implements FeatureBase {
   public static final ChatClickDumperFeature INSTANCE = new ChatClickDumperFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(ChatClickDumperFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory chatClickDumperCategory = ConfigManager.getOrCreateCategoryWithDefaults(DebugModule.INSTANCE.getConfigManager(), "Chat Click Dumper", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE,
      false,
      "Dump Chat Click Events",
      "Prints every clickable part of received chat messages with its click action, to chat and the log. Click a printed line to copy it.",
      null,
      null,
      24,
      null
   );


   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }




   @Subscribe
   public final void onReceive(ChatEvent.Receive receive) {
      if (this.getEnabled()) {
         List list = NebulaChatLogger.resolveItems(receive.getMessage());
         if (!list.isEmpty()) {
            NebulaClient.INSTANCE.getLOGGER().info("[Click Dump] " + receive.getMessage().getString());
            ChatComponentBuilder chatComponentBuilder = new ChatComponentBuilder(null, null, null, null, null, null, null, null, 255, null);
            chatComponentBuilder.setText("Click Dump: ");
            chatComponentBuilder.setColor(Color.GRAY);
            chatComponentBuilder.appendColored(NebulaRuntime.parseTextSecondary(receive.getMessage().getString()), Color.WHITE);
            NebulaChatLogger.processDisplayComponent(ChatComponentBuilder.buildDefault(chatComponentBuilder, null, 1, null));

            for (Pair pair : ((Iterable<kotlin.Pair>)(list))) {
               String str = (String)pair.component1();
               ClickEvent clickEvent = (ClickEvent)pair.component2();
               NebulaClient.INSTANCE.getLOGGER().info("[Click Dump]   \"" + str + "\" -> " + clickEvent);
               ChatComponentBuilder chatComponentBuilder2 = new ChatComponentBuilder(null, null, null, null, null, null, null, null, 255, null);
               chatComponentBuilder2.setText("  \"" + NebulaRuntime.parseTextSecondary(str) + "\" -> " + clickEvent);
               chatComponentBuilder2.setColor(Color.LIGHT_GRAY);
               chatComponentBuilder2.setClickEvent(new CopyToClipboard(clickEvent.toString()));
               chatComponentBuilder2.setHoverEvent(new ShowText(Component.literal("Click to copy")));
               NebulaChatLogger.processDisplayComponent(ChatComponentBuilder.buildDefault(chatComponentBuilder2, null, 1, null));
            }
         }
      }
   }


   @Override
   public SettingCategory getSettingCategory() {
      return chatClickDumperCategory;
   }











}
