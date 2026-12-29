package zip.renebula.client.feature.qol.misc;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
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
import zip.renebula.client.event.PacketEvents.PacketProcessEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
public final class ResourcePackSpooferFeature implements FeatureBase {
   public static final ResourcePackSpooferFeature INSTANCE = new ResourcePackSpooferFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(ResourcePackSpooferFeature.class, "rejectAndSpoof", "getRejectAndSpoof()Z", 0)};
   public static final SettingCategory resourcePackSpooferCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Resource Pack Spoofer", null, 2, null);
   public static final ToggleSetting rejectAndSpoofSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Reject and Spoof Resource Pack", null, null, null, 28, null
   );


   public final boolean getRejectAndSpoof() {
      return (Boolean)rejectAndSpoofSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   public final Identifier resolveHypixelSkyblock(ItemStack stack, Identifier identifier) {
      return this.getRejectAndSpoof() && identifier != null && Objects.equals(identifier.getNamespace(), "hypixel_skyblock")
         ? BuiltInRegistries.ITEM.getKey(stack.getItem())
         : identifier;
   }




   @Subscribe
   public final void onPre(PacketProcessEvent.Pre pre) {
      if (this.getRejectAndSpoof() && pre.getPacket() instanceof ClientboundResourcePackPushPacket) {
         if ((((ClientboundResourcePackPushPacket)pre.getPacket()).url()).startsWith("https://resourcepacks.hypixel.net/SkyBlock")) {
            pre.getConnection().send(new ServerboundResourcePackPacket(((ClientboundResourcePackPushPacket)pre.getPacket()).id(), Action.ACCEPTED));
            pre.getConnection()
               .send(new ServerboundResourcePackPacket(((ClientboundResourcePackPushPacket)pre.getPacket()).id(), Action.SUCCESSFULLY_LOADED));
            pre.cancel();
         }
      }
   }


   @Override
   public SettingCategory getSettingCategory() {
      return resourcePackSpooferCategory;
   }











}
