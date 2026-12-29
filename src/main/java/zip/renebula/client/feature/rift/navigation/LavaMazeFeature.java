package zip.renebula.client.feature.rift.navigation;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import kotlin.Pair;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.StringsKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.skills.RiftModule;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.render.ColorUtil;
import zip.renebula.client.util.render.WorldRender3D;
public final class LavaMazeFeature implements FeatureBase {
   public static final LavaMazeFeature INSTANCE = new LavaMazeFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(LavaMazeFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory lavaMazeCategory = ConfigManager.getOrCreateCategoryWithDefaults(RiftModule.INSTANCE.getConfigManager(), "Lava Maze", null, 2, null);
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE, false, "Lava Maze Helper", "Renders mirrored iron block positions in the lava maze", null, null, 24, null
   );
   public static final Cache lookupCache = Caffeine.newBuilder().expireAfterWrite(5L, TimeUnit.SECONDS).build();

   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }





   @Subscribe
   public final void onRender3DEvent(Render3DEvent render3DEvent) {
      if (this.getEnabled()
         && SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.THE_RIFT
         && MinecraftAccessor.getLevel() != null
         && StringsKt.contains(SkyBlockProfileTracker.INSTANCE.getDEFERRED_TEXT(), "Mirrorverse", true)) {
         Iterable keys = lookupCache.asMap().keySet();

         for (Object item : keys) {
            BlockPos pos = (BlockPos)item;
            WorldRender3D.handleWorldRender(
               WorldRender3D.INSTANCE, render3DEvent, new AABB(pos), ColorUtil.withAlpha(Color.WHITE, 64), Color.WHITE, 0.0, false, false, 56, null
            );
         }
      }
   }


   @Subscribe
   public final void onEnd(ClientTickEvent.End end) {
      if (this.getEnabled() && SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.THE_RIFT && StringsKt.contains(SkyBlockProfileTracker.INSTANCE.getDEFERRED_TEXT(), "Mirrorverse", true)) {
         Pair pair = new Pair(new BlockPos(-105, 51, -105), new BlockPos(-82, 51, -95));
         int x = ((BlockPos)pair.getFirst()).getX();
         int x2 = ((BlockPos)pair.getSecond()).getX();
         for (; x <= x2; x++) {
               int y = ((BlockPos)pair.getFirst()).getY();
               int y2 = ((BlockPos)pair.getSecond()).getY();
               for (; y <= y2; y++) {
                     int z = ((BlockPos)pair.getFirst()).getZ();
                     int z2 = ((BlockPos)pair.getSecond()).getZ();
                     for (; z <= z2; z++) {
                           BlockPos pos = new BlockPos(x, y, z);
                           if (Objects.equals(MinecraftAccessor.getLevel().getBlockState(pos).getBlock(), Blocks.IRON_BLOCK)) {
                              BlockPos pos2 = new BlockPos(x, y, -212 - z);
                              lookupCache.put(pos2, Unit.INSTANCE);
                           }

                     }

               }

         }
      }
   }

   @Override
   public SettingCategory getSettingCategory() {
      return lavaMazeCategory;
   }











}
