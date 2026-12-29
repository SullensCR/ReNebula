package zip.renebula.client.feature.dungeonutils.qol;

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
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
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
import zip.renebula.client.event.PacketEvents.PacketProcessEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;

import zip.renebula.client.feature.dungeonutils.room.DungeonBossPhaseTracker;
public final class AutoCloseChestFeature implements FeatureBase {
   public static final AutoCloseChestFeature INSTANCE = new AutoCloseChestFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(AutoCloseChestFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory autoCloseChestCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "Auto Close Chest", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Enable Auto Close Chest", null, null, null, 28, null);


   @Subscribe
   public final void onPre(PacketProcessEvent.Pre pre) {
      if (this.getEnabled() && pre.getPacket() instanceof ClientboundOpenScreenPacket && DungeonBossPhaseTracker.INSTANCE.isActive()) {
         String str = NebulaRuntime.parseTextSecondary(((ClientboundOpenScreenPacket)pre.getPacket()).getTitle().getString());
         String[] strs = new String[]{"Chest", "Large Chest"};
         if (NebulaRuntime.isPayloadAlt(str, strs)) {
            pre.cancel();
            pre.getConnection().send(new ServerboundContainerClosePacket(((ClientboundOpenScreenPacket)pre.getPacket()).getContainerId()));
         }
      }
   }





   @Override
   public SettingCategory getSettingCategory() {
      return autoCloseChestCategory;
   }











   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

}
