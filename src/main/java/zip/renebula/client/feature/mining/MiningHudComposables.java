package zip.renebula.client.feature.mining;

import androidx.compose.foundation.layout.ColumnScope;
import androidx.compose.runtime.Composable;
import androidx.compose.runtime.ComposableTarget;
import androidx.compose.runtime.Composer;
import androidx.compose.runtime.RecomposeScopeImplKt;
import androidx.compose.runtime.ScopeUpdateScope;
import androidx.compose.runtime.internal.ComposableLambdaKt;
import androidx.compose.ui.graphics.painter.Painter;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import kotlin.Pair;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.SpillingKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function3;
import kotlin.jvm.internal.FunctionReferenceImpl;
import kotlin.jvm.internal.MutablePropertyReference1Impl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.jvm.internal.Reflection;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlin.time.TimeMark;
import kotlin.time.TimeSource.Monotonic;
import kotlin.time.TimeSource.Monotonic.ValueTimeMark;
import kotlinx.coroutines.CompletableDeferred;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.Job;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import zip.renebula.client.assets.IconSource;
import zip.renebula.client.config.ConfigManager;
import zip.renebula.client.config.setting.ActionSetting;
import zip.renebula.client.config.setting.BannerSetting;
import zip.renebula.client.config.setting.ColorSetting;
import zip.renebula.client.config.setting.CustomPlanSetting;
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
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.core.SkyblockMacroBase;
import zip.renebula.client.core.TickScheduler;
import zip.renebula.client.core.TickSchedulerUtils;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.DungeonAndMacroEvents.MacroLifecycleEvent;
import zip.renebula.client.event.SkyBlockEvents.PickaxeAbilityEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.event.FailsafeEvents.WarpOutFailsafeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.combat.healing.HealingPolicy;
import zip.renebula.client.feature.misc.general.JerryHandlerFeature;
import zip.renebula.client.feature.misc.general.PrimalFearHandlerFeature;
import zip.renebula.client.feature.routes.waypoint.ItemPlaceWaypoint;
import zip.renebula.client.feature.routes.engine.MiningRoute;
import zip.renebula.client.feature.routes.engine.RouteBase;
import zip.renebula.client.feature.routes.engine.RouteExecutor;
import zip.renebula.client.feature.routes.engine.RouteRenderingFeature;
import zip.renebula.client.feature.routes.waypoint.RouteWaypoint;
import zip.renebula.client.feature.routes.waypoint.WalkWaypoint;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.mining.MiningModule;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.SkillXpTracker;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.ui.hud.core.HudComposeLocals;
import zip.renebula.client.ui.hud.layout.HudLayoutRegistry;
import zip.renebula.client.ui.hud.core.HudStat;
import zip.renebula.client.ui.hud.core.MacroHudComponents;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.kotlin.KotlinResultUtils;
import zip.renebula.client.util.pathfinding.grid.BlockPathTarget;
import zip.renebula.client.util.pathfinding.etherwarp.EtherwarpExecutorTask;
import zip.renebula.client.util.pathfinding.engine.MacroTravelSettings;
import zip.renebula.client.util.pathfinding.physics.MovementPathExecutor;
import zip.renebula.client.util.pathfinding.grid.PathGeometryHelper;
import zip.renebula.client.util.pathfinding.search.PathResult;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.pathfinding.engine.PathfindingMapCache;
import zip.renebula.client.util.pathfinding.engine.SpatialTargetFactory;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.BlockAim;
import zip.renebula.client.util.rotation.core.EntityAim;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.rotation.human.RotationHandle;
import zip.renebula.client.util.rotation.core.RotationSettings;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.BlockTargetFilter;
import zip.renebula.client.util.world.CachedBlockAccessor;
import zip.renebula.client.util.world.MutableBlockEntry;
import zip.renebula.client.util.world.RaycastUtil;
import zip.renebula.client.util.world.WorldUtils;
import zip.renebula.client.util.world.BlockQueryUtil;
import net.minecraft.core.Direction;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.feature.mining.block.BrokenBlockTracker;
import zip.renebula.client.feature.mining.block.MiningBlock;
import zip.renebula.client.feature.mining.block.MiningBlockPresets;
import zip.renebula.client.feature.mining.block.MiningBlockScorer;
import zip.renebula.client.feature.mining.commissions.GlaciteLanternPlacer;
import zip.renebula.client.feature.mining.commissions.GoldenGoblinCombatTask;
import zip.renebula.client.feature.mining.core.AbstractHeldItemAction;
import zip.renebula.client.feature.mining.core.MiningSessionController;
import zip.renebula.client.feature.mining.core.MiningStatsFetcher;
import zip.renebula.client.feature.mining.core.MiningTargetController;
import zip.renebula.client.feature.mining.core.MiningTargetProfiles;
import zip.renebula.client.feature.mining.core.PickaxeAbilityManager;
import zip.renebula.client.feature.mining.core.PristineDropTracker;
import zip.renebula.client.feature.mining.hotm.HotmPlannerConfig;
import zip.renebula.client.feature.mining.mineshaft.core.EnterMineshaftsFeature;
import zip.renebula.client.feature.mining.mineshaft.core.MineshaftHostBridgeFeature;
import zip.renebula.client.feature.mining.mineshaft.nav.MineshaftCoordinatorFeature;
import zip.renebula.client.feature.mining.mineshaft.step.MineshaftCampfireTask;
import zip.renebula.client.feature.mining.vein.solver.MiningVeinController;
import zip.renebula.client.feature.mining.vein.solver.SiteMiningSession;
import zip.renebula.client.feature.mining.vein.solver.VeinBreakBatch;
import zip.renebula.client.feature.mining.vein.solver.VeinClaimCache;
import zip.renebula.client.feature.mining.vein.solver.VeinContestTracker;
import zip.renebula.client.feature.mining.vein.solver.VeinReachEvaluator;

public final class MiningHudComposables {
      public static final MiningHudComposables INSTANCE = new MiningHudComposables();
      public static Function2 function = ComposableLambdaKt.composableLambdaInstance(-316789530, false, ((kotlin.jvm.functions.Function2) (composer, number) -> MiningHudComposables.composeContent((androidx.compose.runtime.Composer) composer, ((java.lang.Number) number).intValue())));

      public static final Unit composeContent(Composer composer, int idx) {
         if (composer.shouldExecute((idx & 3) != 2, idx & 1)) {
            MiningHudComposables.MiningMacroHudView.renderSection(composer, 0);
         } else {
            composer.skipToGroupEnd();
         }

         return Unit.INSTANCE;
      }

      public final Function2 getFunction() {
         return function;
      }

      public final static class MiningMacroHudView {
         @Composable
         @ComposableTarget(
            applier = "androidx.compose.ui.UiComposable"
         )
         public static final void renderSection(Composer composer2, int idx) {
            composer2 = composer2.startRestartGroup(489350785);
            if (composer2.shouldExecute(idx != 0, idx & 1)) {
               MacroStatsTracker sessionStats2 = MiningMacroFeature.INSTANCE.getSessionStats();
               HudLayoutRegistry.INSTANCE.getTimestamp();
               String str = "Mining Macro";
               String text = "amethyst_shard.png";
               Object obj = null;
               String label = MithrilGourmandHandler.INSTANCE.getLabel();
               if (label == null) {
                  label = MiningMacroFeature.INSTANCE.resolveCustom();
               }

               long val = 0L;
               Object cachedValue = composer2.rememberedValue();
               Object item;
               if (cachedValue == Composer.Companion.getEmpty()) {
                  long val2 = 0L;
                  String text2 = label;
                  Object item2 = null;
                  String text3 = "amethyst_shard.png";
                  String text4 = "Mining Macro";
                  Function0 action = MiningHudComposables.MiningMacroHudView::getRatio;
                  str = text4;
                  text = text3;
                  obj = item2;
                  label = text2;
                  val = val2;
                  composer2.updateRememberedValue(action);
                  item = action;
               } else {
                  item = cachedValue;
               }

               MacroHudComponents.renderSection(
                  str,
                  text,
                  (Painter)obj,
                  label,
                  val,
                  (Function0)item,
                  null,
                  0.0F,
                  true,
                  false,
                  ComposableLambdaKt.rememberComposableLambda(-600363040, true, ((kotlin.jvm.functions.Function3) (columnScope, composer, number) -> MiningHudComposables.MiningMacroHudView.composeContent(sessionStats2, (androidx.compose.foundation.layout.ColumnScope) columnScope, (androidx.compose.runtime.Composer) composer, ((java.lang.Number) number).intValue())), composer2, 54),
                  composer2,
                  100859958,
                  6,
                  724
               );
            } else {
               composer2.skipToGroupEnd();
            }

            ScopeUpdateScope scopeUpdateScope = composer2.endRestartGroup();
            if (scopeUpdateScope != null) {
               scopeUpdateScope.updateScope(((kotlin.jvm.functions.Function2) (composer, number) -> MiningHudComposables.MiningMacroHudView.composeContent(idx, (androidx.compose.runtime.Composer) composer, ((java.lang.Number) number).intValue())));
            }
         }

         public static final float getRatio() {
            return PickaxeAbilityManager.INSTANCE.getFactor();
         }

         @Composable
         @ComposableTarget(
            applier = "androidx.compose.ui.UiComposable"
         )
         public static final Unit composeContent(MacroStatsTracker macroStatsTracker, ColumnScope columnScope, Composer composer, int idx) {
            if (composer.shouldExecute((idx & 17) != 16, idx & 1)) {
               HudStat[] hudStats;
               String str;
               HudStat hudStat;
               label20: {
                  MacroHudComponents.renderSection(macroStatsTracker, composer, MacroStatsTracker.COUNT);
                  hudStats = new HudStat[]{
                     MacroHudComponents.rememberUiValue(macroStatsTracker, composer, MacroStatsTracker.COUNT),
                     MacroHudComponents.rememberUiValue(macroStatsTracker, null, composer, MacroStatsTracker.COUNT, 2),
                     null,
                     null
                  };
                  PickaxeAbilityManager.Mode state = PickaxeAbilityManager.INSTANCE.getState();
                  if (state != null) {
                     str = state.name();
                     if (str != null) {
                        str = NebulaRuntime.parseText(str);
                        if (str != null) {
                           break label20;
                        }
                     }
                  }

                  str = "None";
               }

               hudStat = new HudStat("Pickaxe Ability", str);
               hudStats[2] = hudStat;
               hudStats[3] = MacroHudComponents.resolveLevel(SkillXpTracker.CombatOption.Mining);
               List list = CollectionsKt.listOf(hudStats);
               hudStats = new HudStat[]{
                  MacroHudComponents.createSessionTime(macroStatsTracker),
                  MacroHudComponents.rememberUiValuePrimary(macroStatsTracker, null, composer, MacroStatsTracker.COUNT, 2),
                  MacroHudComponents.resolveTarget(),
                  MacroHudComponents.getState(SkillXpTracker.CombatOption.Mining)
               };
               MacroHudComponents.renderSectionExtra(list, CollectionsKt.listOf(hudStats), composer, HudStat.COMPOSE_STABILITY | HudStat.COMPOSE_STABILITY << 3);
            } else {
               composer.skipToGroupEnd();
            }

            return Unit.INSTANCE;
         }

         public static final Unit composeContent(int idx, Composer composer, int changed) {
            renderSection(composer, RecomposeScopeImplKt.updateChangedFlags(idx | 1));
            return Unit.INSTANCE;
         }
      }
   }
