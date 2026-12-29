package zip.renebula.client.feature.qol.action;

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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult.Type;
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
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.util.player.MinecraftAccessor;

import net.minecraft.world.phys.HitResult;
public final class NoPearlInteractFeature implements FeatureBase {
   public static final NoPearlInteractFeature INSTANCE = new NoPearlInteractFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(NoPearlInteractFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory noPearlInteractCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "No Pearl Interact", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Enable No Pearl Interact", null, null, null, 28, null);

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }


   @Subscribe
   public final void onStartUseItem(ClickInteractionEvent.StartUseItem startUseItem) {
      if (!startUseItem.isCancelled()) {
         if (this.getEnabled() && startUseItem.getHitResult().getType() == Type.BLOCK) {
            ItemStack selectedItem = MinecraftAccessor.getPlayer().getInventory().getSelectedItem();
            if (!selectedItem.isEmpty()
               && selectedItem.getItem() instanceof EnderpearlItem
               && selectedItem.getItemName().getString().contains("Ender Pearl")) {
               startUseItem.cancel();
               ((zip.renebula.client.mixins.accessor.MinecraftAccessor)MinecraftAccessor.getInstance()).nebulaClient$setRightClickDelay(4);
               InteractionResult interactionResult = MinecraftAccessor.getInstance().gameMode.useItem(MinecraftAccessor.getPlayer(), InteractionHand.MAIN_HAND);
               if (interactionResult instanceof Success) {
                  if (((Success)interactionResult).swingSource() == SwingSource.CLIENT) {
                     MinecraftAccessor.getPlayer().swing(InteractionHand.MAIN_HAND);
                  }

                  MinecraftAccessor.getInstance().gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
               }
            }
         }
      }
   }





   @Override
   public SettingCategory getSettingCategory() {
      return noPearlInteractCategory;
   }











}
