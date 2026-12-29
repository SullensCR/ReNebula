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

public final class BlockPosTask extends SuspendLambda implements Function2<Object, Object, Object> {

        public Object coroutineSlot;

        public Object coroutineSlotPrimary;

        public Object coroutineSlotSecondary;

        public Object coroutineSlotFallback;

        public int label;

        public Object receiver;

        public final BlockPos blockPos;

        public final BlockPos blockPosPrimary;

        public BlockPosTask(BlockPos blockPos2, BlockPos blockPosPrimary2, Continuation continuation) {
            super(2, continuation);
            this.blockPos = blockPos2;
            this.blockPosPrimary = blockPosPrimary2;
        }

        // $VF: Handled exception range with multiple entry points by splitting it
        // $VF: Inserted dummy exception handlers to handle obfuscated exceptions
        @Override
        public final Object invokeSuspend(Object obj) {
            Object item;
            label58: {
                Object ex;
                label57: {
                    label62: {
                        CoroutineScope receiver2 = (CoroutineScope) this.receiver;
                        Object coroutineSuspended = IntrinsicsKt.getCOROUTINE_SUSPENDED();
                        BlockPos pos;
                        BlockPos pos2;
                        switch(this.label) {
                            case 0:
                                ResultKt.throwOnFailure(obj);
                                CoroutineScope scope = receiver2;
                                pos = this.blockPos;
                                pos2 = this.blockPosPrimary;
                                try {
                                    item = scope;
                                    this.receiver = SpillingKt.nullOutSpilledVariable(receiver2);
                                    this.coroutineSlot = pos;
                                    this.coroutineSlotPrimary = pos2;
                                    this.coroutineSlotSecondary = SpillingKt.nullOutSpilledVariable(scope);
                                    this.label = 1;
                                    ex = MiningMacroFeature.executeAsync(MiningMacroFeature.INSTANCE, pos, this);
                                } catch (Throwable throwable) {
                                    ex = throwable;
                                    break label57;
                                }
                                if (ex == coroutineSuspended) {
                                    return coroutineSuspended;
                                }
                                break;
                            case 1:
                                boolean flag = false;
                                item = this.coroutineSlotSecondary;
                                pos2 = (BlockPos) this.coroutineSlotPrimary;
                                pos = (BlockPos) this.coroutineSlot;
                                try {
                                    ResultKt.throwOnFailure(obj);
                                    ex = obj;
                                    break;
                                } catch (Throwable throwable2) {
                                    ex = throwable2;
                                    break label57;
                                }
                            case 2:
                                boolean matched = false;
                                boolean matched2 = false;
                                CompletableDeferred coroutineSlotFallback2 = (CompletableDeferred) this.coroutineSlotFallback;
                                BlockPosTask coroutineSlotSecondary2 = (BlockPosTask) this.coroutineSlotSecondary;
                                Pair coroutineSlotPrimary2 = (Pair) this.coroutineSlotPrimary;
                                item = this.coroutineSlot;
                                try {
                                    ResultKt.throwOnFailure(obj);
                                    break label62;
                                } catch (Throwable throwable3) {
                                    ex = throwable3;
                                    break label57;
                                }
                            default:
                                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                        }
                        try {
                            Object pair = (ex);
                            CompletableDeferred completableDeferred = KotlinReflectBridge.CompletableDeferredKt_CompletableDeferred$default(null, 1, null);
                            NebulaRuntime.processCompletionCallbackPrimary(new BlockPosTask.CompletableDeferredHolder(completableDeferred, pos2, pos, ((Pair) pair)));
                            this.receiver = SpillingKt.nullOutSpilledVariable(receiver2);
                            this.coroutineSlot = SpillingKt.nullOutSpilledVariable(item);
                            this.coroutineSlotPrimary = SpillingKt.nullOutSpilledVariable(pair);
                            this.coroutineSlotSecondary = SpillingKt.nullOutSpilledVariable(this);
                            this.coroutineSlotFallback = SpillingKt.nullOutSpilledVariable(completableDeferred);
                            this.label = 2;
                            ex = completableDeferred.await(this);
                        } catch (Throwable throwable4) {
                            ex = throwable4;
                            break label57;
                        }
                        if (ex == coroutineSuspended) {
                            return coroutineSuspended;
                        }
                    }
                    try {
                        item = KotlinResultUtils.of(Unit.INSTANCE);
                        break label58;
                    } catch (Throwable throwable5) {
                        ex = throwable5;
                    }
                }
                Throwable ex2 = ((Throwable) ex);
                item = KotlinResultUtils.of(ResultKt.createFailure(ex2));
            }
            Throwable ex3 = KotlinResultUtils.exceptionOrNull(item);
            if (ex3 != null) {
                Throwable ex4 = ex3;
                ex4.printStackTrace();
                MiningMacroFeature.setActiveJob(null);
            }
            return Unit.INSTANCE;
        }

        @Override
        public final Continuation create(Object obj, Continuation continuation) {
            BlockPosTask blockPosTask = new BlockPosTask(this.blockPos, this.blockPosPrimary, continuation);
            blockPosTask.receiver = obj;
            return blockPosTask;
        }

        public final Object launchCoroutine(CoroutineScope scope, Continuation continuation) {
            return ((BlockPosTask) this.create(scope, continuation)).invokeSuspend(Unit.INSTANCE);
        }

        @Override
        public Object invoke(Object obj, Object obj2) {
            return this.launchCoroutine((CoroutineScope) obj, (Continuation) obj2);
        }

        public static final class CompletableDeferredHolder implements Runnable {

            public final CompletableDeferred completableDeferred;

            public final BlockPos blockPos;

            public final BlockPos blockPosPrimary;

            public final Pair pair;

            public CompletableDeferredHolder(CompletableDeferred completableDeferred2, BlockPos blockPos2, BlockPos blockPosPrimary2, Pair pair2) {
                this.completableDeferred = completableDeferred2;
                this.blockPos = blockPos2;
                this.blockPosPrimary = blockPosPrimary2;
                this.pair = pair2;
            }

            @Override
            public final void run() {
                CompletableDeferred completableDeferred2 = this.completableDeferred;
                if (MiningMacroFeature.getActiveJob() != null) {
                    MiningMacroFeature.setActiveJob(null);
                }
                completableDeferred2.complete(Unit.INSTANCE);
            }
        }
    }
