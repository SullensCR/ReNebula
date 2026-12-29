package zip.renebula.client.feature.qol.action;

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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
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
import zip.renebula.client.core.ActionLockRegistry;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.InputEvents.ClickInteractionEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.feature.slayer.core.HellionShieldManager;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.util.inventory.HotbarSwapManager;
import zip.renebula.client.util.player.MinecraftAccessor;
public final class DaggerSwapperFeature implements FeatureBase {
   public static final DaggerSwapperFeature INSTANCE = new DaggerSwapperFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(DaggerSwapperFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory daggerSwapperCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Dagger Swapper", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Enable Dagger Swapper", null, null, null, 28, null);

   @Subscribe
   public final void onStartAttack(ClickInteractionEvent.StartAttack startAttack) {
      if (this.getEnabled()) {
         if (SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.CRIMSON_ISLE) {
            if (MacroLifecycleManager.INSTANCE.getActiveMacro() == null) {
               if (!(MinecraftAccessor.getPlayer().getMainHandItem().getItem() instanceof BowItem)) {
                  HitResult hitResult = startAttack.getHitResult();
                  if (hitResult instanceof EntityHitResult) {
                     Entity entity = (hitResult instanceof EntityHitResult ? (EntityHitResult)hitResult : null).getEntity();
                     if (entity != null) {
                        Entity entity2 = entity;
                        HellionShieldManager.Contract contract = HellionShieldManager.INSTANCE.resolveEntitySecondary(entity2);
                        if (contract == null) {
                           return;
                        }

                        HellionShieldManager.Contract contract2 = contract;
                        if (Objects.equals(contract2, HellionShieldManager.Contract.Ready.INSTANCE)) {
                           return;
                        }

                        startAttack.cancel();
                        if (!HotbarSwapManager.INSTANCE.isState() && !ActionLockRegistry.INSTANCE.isAnyLockActive()) {
                           if (Objects.equals(contract2, HellionShieldManager.Contract.Toggle.INSTANCE)) {
                              HellionShieldManager.INSTANCE.isState();
                           } else if (contract2 instanceof HellionShieldManager.Contract.Swap) {
                              if (((HellionShieldManager.Contract.Swap)contract2).isLeaveToggle()) {
                                 HellionShieldManager.INSTANCE.isState();
                              }

                              HotbarSwapManager.invokeWithDefaults(
                                 HotbarSwapManager.INSTANCE, ((HellionShieldManager.Contract.Swap)contract2).getSlot(), false, null, 6, null
                              );
                           }

                           return;
                        }

                        return;
                     }
                  }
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
      return daggerSwapperCategory;
   }











}
