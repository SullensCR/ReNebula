package zip.renebula.client.feature.miningqol.core;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentHashMap.KeySetView;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.EntityTypes;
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
import zip.renebula.client.event.PacketEvents.PacketEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.mining.MiningQolModule;
public final class ThystHiderFeature implements FeatureBase {
   public static final ThystHiderFeature INSTANCE = new ThystHiderFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(ThystHiderFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory thystHiderCategory = ConfigManager.getOrCreateCategoryWithDefaults(MiningQolModule.INSTANCE.getConfigManager(), "Thyst Hider", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Enable Thyst Hider", null, null, null, 28, null);
   public static final KeySetView keySetView = ConcurrentHashMap.newKeySet();

   @Subscribe
   public final void onReceive(PacketEvent.Receive receive) {
      if (this.getEnabled()) {
         Packet packet = receive.getPacket();
         if (packet instanceof ClientboundAddEntityPacket) {
            ClientboundAddEntityPacket clientboundAddEntityPacket = (packet instanceof ClientboundAddEntityPacket ? (ClientboundAddEntityPacket)packet : null);
            if (keySetView.remove(clientboundAddEntityPacket.getId()) && Objects.equals(clientboundAddEntityPacket.getType(), EntityTypes.ARMOR_STAND)) {
               receive.cancel();
            } else if (Objects.equals(clientboundAddEntityPacket.getType(), EntityTypes.ENDERMITE)) {
               keySetView.add(clientboundAddEntityPacket.getId() + 1);
               receive.cancel();
            }
         }
      }
   }


   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }




   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      keySetView.clear();
   }


   @Override
   public SettingCategory getSettingCategory() {
      return thystHiderCategory;
   }











}
