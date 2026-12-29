package zip.renebula.client.feature.dungeonutils.secret;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.ranges.IntRange;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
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
import zip.renebula.client.event.InputEvents.ClickInteractionEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dungeons.DungeonUtilsModule;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.world.WorldUtils;
import zip.renebula.client.feature.dungeonutils.qol.DungeonSwapQueue;
import zip.renebula.client.feature.dungeonutils.room.DungeonBossPhaseTracker;
public final class SuperboomSwapFeature implements FeatureBase {
   public static final SuperboomSwapFeature INSTANCE = new SuperboomSwapFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(SuperboomSwapFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory superboomSwapCategory = ConfigManager.getOrCreateCategoryWithDefaults(DungeonUtilsModule.INSTANCE.getConfigManager(), "Superboom Swap", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Enable Superboom Swap", "Automatically switches to Superboom TNT when clicking a cracked wall.", null, null, 24, null
   );
   public static final Set entries;
   public static final Set secondaryEntries;

   private boolean matchesEntries(ItemStack stack) {
      return entries.contains(SkyBlockItemUtils.resolveText(stack));
   }

   private boolean matchesBlockPos(BlockPos pos) {
      return Objects.equals(WorldUtils.getLoadedBlockState(pos).getBlock(), Blocks.CRACKED_STONE_BRICKS);
   }


   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   @Override
   public SettingCategory getSettingCategory() {
      return superboomSwapCategory;
   }











   private boolean canHandleEntry(ClickInteractionEvent clickInteractionEvent) {
      if (clickInteractionEvent.isCancelled()) {
         return false;
      } else if (this.getEnabled() && DungeonBossPhaseTracker.INSTANCE.isActive()) {
         HitResult hitResult = clickInteractionEvent.getHitResult();
         Object blockHitResult = hitResult instanceof BlockHitResult ? hitResult : null;
         if (!(hitResult instanceof BlockHitResult)) {
            return false;
         } else {
            BlockHitResult blockHitResult2 = ((BlockHitResult) blockHitResult);
            if (!this.matchesBlockPosSecondary(blockHitResult2.getBlockPos())) {
               return false;
            } else {
               Inventory inventory = MinecraftAccessor.getPlayer().getInventory();
               if (!this.matchesEntries(inventory.getSelectedItem())) {
                  Iterable intRange = new IntRange(0, 8);
                  Iterator it = intRange.iterator();

                  blockHitResult = null;
                  while (it.hasNext()) {

                     Object obj = it.next();
                     int idx = ((Number)obj).intValue();
                     if (INSTANCE.matchesEntries(inventory.getItem(idx))) {
                        blockHitResult = obj;
                        break;
                     }
                  }

                  Object intVal = (blockHitResult);
                  if ((java.lang.Integer)(blockHitResult) == null) {
                     return false;
                  }

                  int index = ((Integer) intVal);
                  if (!DungeonSwapQueue.INSTANCE.shouldPendingQueue(index)) {
                     clickInteractionEvent.cancel();
                     return false;
                  }
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   static {
String[] strs = new String[]{"SUPERBOOM_TNT", "INFINITE_SUPERBOOM_TNT"};
      entries = SetsKt.setOf(strs);
      Set set = SetsKt.createSetBuilder();
      Set set2 = set;

      for (int i = -1; i < 2; i++) {
         for (int j = -1; j < 2; j++) {
            if (i != 0 || j != 0) {
               set2.add(new BlockPos(i, j, 0));
               set2.add(new BlockPos(0, j, i));
            }
         }
      }

      secondaryEntries = SetsKt.build(set);
   }

   @Subscribe
   public final void onStartUseItem(ClickInteractionEvent.StartUseItem startUseItem) {
      if (this.canHandleEntry(startUseItem)) {
         startUseItem.cancel();
         ((zip.renebula.client.mixins.accessor.MinecraftAccessor)MinecraftAccessor.getInstance()).invokeStartAttack();
      }
   }

   private boolean matchesBlockPosSecondary(BlockPos pos) {
      if (!this.matchesBlockPos(pos)) {
         return false;
      } else {
         ArrayDeque arrayDeque = new ArrayDeque();
         HashSet set = new HashSet();
         arrayDeque.add(pos);
         set.add(pos);
         int idx = 0;

         while (!arrayDeque.isEmpty()) {
            BlockPos pos2 = (BlockPos)arrayDeque.removeFirst();
            if (++idx >= 4) {
               return true;
            }

            for (BlockPos pos3 : ((Iterable<BlockPos>)(secondaryEntries))) {
               BlockPos pos4 = pos2.offset(pos3);
               if (set.add(pos4) && this.matchesBlockPos(pos4)) {
                  arrayDeque.addLast(pos4);
               }
            }
         }

         return false;
      }
   }

   @Subscribe
   public final void onStartAttack(ClickInteractionEvent.StartAttack startAttack) {
      this.canHandleEntry(startAttack);
   }

}
