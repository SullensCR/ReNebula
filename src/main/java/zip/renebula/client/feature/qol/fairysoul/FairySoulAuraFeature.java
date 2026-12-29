package zip.renebula.client.feature.qol.fairysoul;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.MutablePropertyReference1Impl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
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
import zip.renebula.client.event.InputEvents.HandleKeybindsEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.general.QolModule;
import zip.renebula.client.skyblock.npc.SkyBlockWikiNpcLookup;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.text.NebulaChatLogger;
public final class FairySoulAuraFeature implements FeatureBase {
   public static final FairySoulAuraFeature INSTANCE = new FairySoulAuraFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{
         new MutablePropertyReference1Impl(FairySoulAuraFeature.class, "enabled", "getEnabled()Z", 0),
         new PropertyReference1Impl(
            FairySoulAuraFeature.class, "keybind", "getKeybind()Lzip/renebula/client/config/setting/Keybind;", 0
         ),
         new PropertyReference1Impl(FairySoulAuraFeature.class, "playSound", "getPlaySound()Z", 0)
      };
   public static final SettingCategory fairySoulAuraCategory = ConfigManager.getOrCreateCategoryWithDefaults(QolModule.INSTANCE.getConfigManager(), "Fairy Soul Aura", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, false, "Enable Fairy Soul Aura", null, null, null, 28, null);
   public static final KeybindSetting toggleFairySoulAuraKeybindSetting = FeatureBase.keybindSettingWithDefaults(
      INSTANCE, InputController.INSTANCE.getKeyFromCode(-1), "Toggle Fairy Soul Aura Keybind", null, ((kotlin.jvm.functions.Function1) boolVal -> FairySoulAuraFeature.resolveEnabled(((java.lang.Boolean) boolVal).booleanValue())), null, null, 52, null
   );
   public static final ToggleSetting playSoundSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Play Sound on Click", null, ((kotlin.jvm.functions.Function0) FairySoulAuraFeature::shouldAuraReady), null, 20, null
   );
   public static final HashMap entriesMap = new HashMap();

   public static final boolean canHandleArmorStand(ArmorStand armorStand) {
      return Objects.equals(
         MobHeadTextureUtil.resolveLabelForEntity(armorStand, null, 1, null),
         "eyJ0aW1lc3RhbXAiOjE1ODY2NjcxNjgzNzksInByb2ZpbGVJZCI6ImJlY2RkYjI4YTJjODQ5YjRhOWIwOTIyYTU4MDUxNDIwIiwicHJvZmlsZU5hbWUiOiJTdFR2Iiwic2lnbmF0dXJlUmVxdWlyZWQiOnRydWUsInRleHR1cmVzIjp7IlNLSU4iOnsidXJsIjoiaHR0cDovL3RleHR1cmVzLm1pbmVjcmFmdC5uZXQvdGV4dHVyZS8yOTllYTEyMGJkODNkMGM4MWEzYzQ2MjdmNWJjZTFiMTJmYjAzYmNiNTc3NzljNjNkY2M3N2UzZjRhZThhNzkzIn19fQ=="
      );
   }

   public static final boolean shouldAuraReady() {
      return !INSTANCE.getEnabled();
   }

   public static final boolean canHandleArmorStandSecondary(ArmorStand armorStand) {
      return MinecraftAccessor.getPlayer().isWithinEntityInteractionRange(armorStand, 0.0);
   }

   public static final Unit resolveEnabled(boolean flag) {
      if (flag) {
         INSTANCE.setEnabled(!INSTANCE.getEnabled());
         if (INSTANCE.getEnabled()) {
            NebulaChatLogger.processTextAlternate("Fairy Soul Aura", "Enabled");
         } else {
            NebulaChatLogger.processTextSecondary("Fairy Soul Aura", "Disabled");
         }
      }

      return Unit.INSTANCE;
   }

   public static final boolean shouldEntriesMap(ArmorStand armorStand) {
      CooldownTimer cooldownTimer = (CooldownTimer)entriesMap.get(armorStand.getId());
      return (cooldownTimer != null) && (!CooldownTimer.hasElapsedWithDefaults(cooldownTimer, false, 1, null));
   }

   @Subscribe
   public final void onPre(HandleKeybindsEvent.Pre pre) {
      if (this.getEnabled()
         && MinecraftAccessor.getPlayer() != null
         && MinecraftAccessor.getLevel() != null
         && MinecraftAccessor.getInstance().gameMode != null) {
         ArmorStand armorStand2 = this.resolveArmorStand(((kotlin.jvm.functions.Function1) armorStand -> FairySoulAuraFeature.shouldEntriesMap((ArmorStand) armorStand)));
         if (armorStand2 != null) {
            ArmorStand armorStand3 = armorStand2;
            if (invokeWithDefaults(this, armorStand3, false, 2, null)) {
               Map map = entriesMap;
               Integer id = armorStand3.getId();
               CooldownTimer cooldownTimer = new CooldownTimer(DurationKt.toDuration(15, DurationUnit.SECONDS));
               map.put(id, cooldownTimer);
               if (this.getPlaySound()) {
                  MinecraftAccessor.getPlayer().playSound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.value(), 1.0F, 2.0F);
               }
            }
         }
      }
   }





   public final boolean canHandleArmorStand(ArmorStand armorStand, boolean flag) {
      LocalPlayer player = MinecraftAccessor.getPlayer();
      if (MinecraftAccessor.getInstance().gui.screen() != null || player.isSpectator() || player.isUsingItem() || armorStand.isMarker()) {
         return false;
      } else if (!MinecraftAccessor.getInstance().gameMode.isDestroying() && !player.isHandsBusy()) {
         InteractionHand MAIN_HAND = InteractionHand.MAIN_HAND;
         ItemStack itemInHand = player.getItemInHand(MAIN_HAND);
         if (!itemInHand.isItemEnabled(MinecraftAccessor.getLevel().enabledFeatures())) {
            return false;
         } else {
            Vec3 eyePosition = player.getEyePosition();
            Vec3 vec = (Vec3)armorStand.getBoundingBox().clip(eyePosition, armorStand.getBoundingBox().getCenter()).orElse(eyePosition);
            if (vec == null) {
               return false;
            } else {
               Vec3 vec2 = vec;
               if (!flag) {
                  ((zip.renebula.client.mixins.accessor.MinecraftAccessor)MinecraftAccessor.getInstance()).nebulaClient$setRightClickDelay(4);
                  InteractionResult interactionResult = MinecraftAccessor.getInstance().gameMode.interact(player, armorStand, new EntityHitResult(armorStand, vec2), MAIN_HAND);
                  if (interactionResult instanceof Success && ((Success)interactionResult).swingSource() == SwingSource.CLIENT) {
                     MinecraftAccessor.getPlayer().swing(MAIN_HAND);
                  }

                  return true;
               } else if (((zip.renebula.client.mixins.accessor.MinecraftAccessor)MinecraftAccessor.getInstance()).getMissTime() <= 0
                  && !itemInHand.has(DataComponents.PIERCING_WEAPON)
                  && !player.cannotAttackWithItem(itemInHand, 0)) {
                  AttackRange attackRange = (AttackRange)itemInHand.get(DataComponents.ATTACK_RANGE);
                  if ((attackRange != null) && (!attackRange.isInRange(player, vec2))) {
                     return false;
                  } else {
                     MinecraftAccessor.getInstance().gameMode.attack(player, armorStand);
                     player.swing(MAIN_HAND);
                     return true;
                  }
               } else {
                  return false;
               }
            }
         }
      } else {
         return false;
      }
   }

   @Subscribe
   public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
      entriesMap.clear();
   }


   public final ArmorStand resolveArmorStand(Function1 callback) {
      Vec3 eyePosition = MinecraftAccessor.getPlayer().getEyePosition();
      Sequence sequence = MobHeadTextureUtil.getSequence();
      sequence = SequencesKt.filterNot(
         SequencesKt.filter(
            SequencesKt.filter(
               SequencesKt.filter(SequencesKt.filter(sequence, FairySoulAuraFeature.ActionCallback.INSTANCE), ((kotlin.jvm.functions.Function1) armorStand -> FairySoulAuraFeature.canHandleArmorStand((ArmorStand) armorStand))),
               ((kotlin.jvm.functions.Function1) armorStand -> FairySoulAuraFeature.canHandleArmorStandAlt((ArmorStand) armorStand))
            ),
            ((kotlin.jvm.functions.Function1) armorStand -> FairySoulAuraFeature.canHandleArmorStandSecondary((ArmorStand) armorStand))
         ),
         callback
      );
      Iterator it = sequence.iterator();
      Object obj;
      if (!it.hasNext()) {
         obj = null;
      } else {
         Object item = it.next();
         if (!it.hasNext()) {
            obj = item;
         } else {
            ArmorStand armorStand2 = (ArmorStand)item;
            double distSq = eyePosition.distanceToSqr(armorStand2.getEyePosition());

            do {
               Object item2 = it.next();
               ArmorStand armorStand3 = (ArmorStand)item2;
               double distSq2 = eyePosition.distanceToSqr(armorStand3.getEyePosition());
               if (Double.compare(distSq, distSq2) > 0) {
                  item = item2;
                  distSq = distSq2;
               }
            } while (it.hasNext());

            obj = item;
         }
      }

      return (ArmorStand)obj;
   }

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

   private void setEnabled(boolean flag) {
      enabledSetting.setValueDelegate(this, DELEGATED_PROPERTIES[0], Boolean.valueOf(flag));
   }

   @Override
   public SettingCategory getSettingCategory() {
      return fairySoulAuraCategory;
   }








   public static boolean invokeWithDefaults(FairySoulAuraFeature fairySoulAuraFeature, ArmorStand armorStand, boolean flag, int idx, Object obj) {
      if ((idx & 2) != 0) {
         flag = false;
      }

      return fairySoulAuraFeature.canHandleArmorStand(armorStand, flag);
   }




   public static final boolean canHandleArmorStandAlt(ArmorStand armorStand) {
      return MinecraftAccessor.getLevel().getWorldBorder().isWithinBounds(armorStand.blockPosition());
   }

   private boolean getPlaySound() {
      return (Boolean)playSoundSetting.getValueDelegate(this, DELEGATED_PROPERTIES[2]);
   }


   public static final class ActionCallback implements Function1 {
      public static final FairySoulAuraFeature.ActionCallback INSTANCE = new FairySoulAuraFeature.ActionCallback();

      public final Boolean resolveFlag(Object obj) {
         return obj instanceof ArmorStand;
      }

      @Override
      public Object invoke(Object obj) {
         return this.resolveFlag(obj);
      }
   }
}
