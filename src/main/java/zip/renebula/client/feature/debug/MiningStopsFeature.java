package zip.renebula.client.feature.debug;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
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
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.block.ActiveBlockAimTarget;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.feature.mining.MiningMacroFeature;
import zip.renebula.client.feature.mining.core.MiningSessionController;
import zip.renebula.client.feature.mining.block.PlannedBlockBreak;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.dev.DebugModule;
import zip.renebula.client.util.render.ColorUtil;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.WorldUtils;
public final class MiningStopsFeature implements FeatureBase {
   public static final MiningStopsFeature INSTANCE = new MiningStopsFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(MiningStopsFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final SettingCategory miningStopsCategory = ConfigManager.getOrCreateCategoryWithDefaults(DebugModule.INSTANCE.getConfigManager(), "Mining Stops", null, 2, null);
   public static final Role role = Role.NoPermDev;
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(
      INSTANCE,
      false,
      "Show Mining Stops",
      "While the Mining Macro plans its stops, draws the block it mines, the next block with the spot it is mined from, the walk there, and the vein it goes to next.",
      null,
      null,
      24,
      null
   );
   public static final Color TINT_COLOR = new Color(255, 170, 0);
   public static final Color TINT_COLOR_PRIMARY = new Color(0, 220, 255);

   @Subscribe
   public final void onRender3DEvent(Render3DEvent render3DEvent) {
      if (this.getEnabled() && Objects.equals(MacroLifecycleManager.INSTANCE.getActiveMacro(), MiningMacroFeature.INSTANCE)) {
         MiningSessionController contextSecondaryAlt = MiningMacroFeature.INSTANCE.getContextSecondaryAlt();
         ActiveBlockAimTarget activeBlockTarget = contextSecondaryAlt.getActiveBlockTarget();
         if (activeBlockTarget != null) {
            ActiveBlockAimTarget activeBlockAimTarget = activeBlockTarget;
            WorldRender3D.handleWorldRender(
               WorldRender3D.INSTANCE,
               render3DEvent,
               new AABB(activeBlockAimTarget.getBlockPos()),
               ColorUtil.withAlpha(TINT_COLOR, 70),
               TINT_COLOR,
               0.0,
               false,
               false,
               8,
               null
            );
            WorldRender3D.handleWorldRender(
               WorldRender3D.INSTANCE,
               render3DEvent,
               WorldUtils.centerOf(activeBlockAimTarget.getBlockPos()).add(0.0, 1.2, 0.0),
               NebulaChatLogger.resolveLabelComponent(activeBlockAimTarget.getSamplePoints().size() + " blocks"),
               TINT_COLOR,
               false,
               0.0,
               false,
               0.0F,
               null,
               240,
               null
            );

            for (BlockPos pos : ((Iterable<BlockPos>)(activeBlockAimTarget.getSamplePoints()))) {
               WorldRender3D.handleWorldRender(
                  WorldRender3D.INSTANCE,
                  render3DEvent,
                  new AABB(pos),
                  ColorUtil.withAlpha(TINT_COLOR, 35),
                  ColorUtil.withAlpha(TINT_COLOR, 160),
                  0.0,
                  false,
                  false,
                  8,
                  null
               );
            }
         }

         PlannedBlockBreak nextPlannedBlock = contextSecondaryAlt.getNextPlannedBlock();
         if (nextPlannedBlock != null) {
            PlannedBlockBreak plannedBlockBreak = nextPlannedBlock;
            WorldRender3D.handleWorldRender(
               WorldRender3D.INSTANCE,
               render3DEvent,
               new AABB(plannedBlockBreak.getStandBlockPos()),
               ColorUtil.withAlpha(TINT_COLOR_PRIMARY, 70),
               TINT_COLOR_PRIMARY,
               0.0,
               false,
               false,
               8,
               null
            );
            WorldRender3D.handleWorldRenderAlt(
               WorldRender3D.INSTANCE,
               render3DEvent,
               plannedBlockBreak.getEyeOrigin(),
               WorldUtils.centerOf(plannedBlockBreak.getBlockPos()),
               ColorUtil.withAlpha(TINT_COLOR_PRIMARY, 90),
               0.0,
               false,
               8,
               null
            );
         }

         Iterable queuedTargets = contextSecondaryAlt.getQueuedTargets();
         Iterator it = queuedTargets.iterator();
         if (!it.hasNext()) {
            CollectionsKt.emptyList();
         } else {
            List list = new ArrayList();
            Object obj = it.next();

            while (it.hasNext()) {
               Object item2 = it.next();
               Vec3 vec = (Vec3)item2;
               Vec3 vec2 = (Vec3)obj;
               WorldRender3D.handleWorldRenderAlt(
                  WorldRender3D.INSTANCE, render3DEvent, vec2.add(0.0, 0.1, 0.0), vec.add(0.0, 0.1, 0.0), TINT_COLOR_PRIMARY, 0.0, false, 8, null
               );
               list.add(Unit.INSTANCE);
               obj = item2;
            }
         }

         queuedTargets = contextSecondaryAlt.getPlannedBlockPositions();
         int idx = 0;

         for (Object item : queuedTargets) {
            int index = idx++;
            if (index < 0) {
               CollectionsKt.throwIndexOverflow();
            }

            BlockPos pos2 = (BlockPos)item;
            WorldRender3D.handleWorldRender(
               WorldRender3D.INSTANCE,
               render3DEvent,
               WorldUtils.centerOf(pos2),
               NebulaChatLogger.resolveLabelComponent(String.valueOf(index + 1)),
               Color.WHITE,
               false,
               0.0,
               false,
               0.0F,
               null,
               240,
               null
            );
         }
      }
   }






   @Override
   public SettingCategory getSettingCategory() {
      return miningStopsCategory;
   }





   @Override
   public Role getRequiredRole() {
      return role;
   }






   private boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }

}
