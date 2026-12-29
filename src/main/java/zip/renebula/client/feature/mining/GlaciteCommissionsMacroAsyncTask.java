package zip.renebula.client.feature.mining;

import androidx.compose.runtime.Composer;
import androidx.compose.runtime.MutableState;
import androidx.compose.runtime.State;
import androidx.compose.runtime.internal.ComposableLambdaKt;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Pair;
import kotlin.ResultKt;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.SpillingKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.functions.Function3;
import kotlin.jvm.internal.FunctionReferenceImpl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.jvm.internal.Reflection;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlinx.coroutines.CompletableDeferred;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.coroutines.Job;
import kotlinx.serialization.json.JsonObjectBuilder;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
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
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.event.FailsafeEvents.WarpOutFailsafeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.misc.general.JerryHandlerFeature;
import zip.renebula.client.feature.misc.general.PrimalFearHandlerFeature;
import zip.renebula.client.feature.routes.waypoint.ItemPlaceWaypoint;
import zip.renebula.client.feature.routes.engine.MiningRoute;
import zip.renebula.client.feature.routes.engine.MultiRoute;
import zip.renebula.client.feature.routes.engine.RouteBase;
import zip.renebula.client.feature.routes.engine.RouteExecutor;
import zip.renebula.client.feature.routes.waypoint.RouteWaypoint;
import zip.renebula.client.feature.routes.waypoint.WalkWaypoint;
import zip.renebula.client.feature.routes.engine.WarpRoute;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.mining.GlaciteCommissionsModule;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.network.telemetry.NebulaTelemetryClient;
import zip.renebula.client.skyblock.area.AreaRequirement;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.tab.TabListManager;
import zip.renebula.client.ui.hud.core.HudComposeLocals;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.inventory.HotbarSwapManager;
import zip.renebula.client.util.io.DesktopNotificationService;
import zip.renebula.client.util.kotlin.ComposeStateUtils;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.kotlin.KotlinResultUtils;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.math.CooldownTimer;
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
import zip.renebula.client.util.player.MovementController;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.EntityAim;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.rotation.human.RotationHandle;
import zip.renebula.client.util.rotation.core.RotationSettings;
import zip.renebula.client.util.rotation.core.ViewAim;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.CachedBlockAccessor;
import zip.renebula.client.util.world.MutableBlockEntry;
import zip.renebula.client.util.world.RaycastUtil;
import zip.renebula.client.util.world.WorldUtils;
import zip.renebula.client.util.world.BlockQueryUtil;
import net.minecraft.core.Direction;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.feature.mining.block.BrokenBlockTracker;
import zip.renebula.client.feature.mining.block.ConfigurableBlockSelector;
import zip.renebula.client.feature.mining.block.MiningBlock;
import zip.renebula.client.feature.mining.block.MiningBlockPresets;
import zip.renebula.client.feature.mining.block.MiningBlockScorer;
import zip.renebula.client.feature.mining.commissions.GlaciteCommissionsHud;
import zip.renebula.client.feature.mining.commissions.GoldenGoblinCombatTask;
import zip.renebula.client.feature.mining.core.MiningStatsFetcher;
import zip.renebula.client.feature.mining.core.MiningTargetController;
import zip.renebula.client.feature.mining.core.MiningTargetProfiles;
import zip.renebula.client.feature.mining.core.PickaxeAbilityManager;
import zip.renebula.client.feature.mining.hotm.HotmPlannerConfig;
import zip.renebula.client.feature.mining.vein.solver.VeinClaimCache;
import zip.renebula.client.feature.mining.vein.solver.VeinContestTracker;

public final class GlaciteCommissionsMacroAsyncTask extends SuspendLambda implements Function2<Object, Object, Object> {

        public Object payload;

        public Object primaryPayload;

        public Object secondaryPayload;

        public Object alternatePayload;

        public int label;

        public Object receiver;

        public final BlockPos blockPos;

        public final BlockPos primaryBlockPos;

        public GlaciteCommissionsMacroAsyncTask(BlockPos blockPos2, BlockPos primaryBlockPos2, Continuation continuation) {
            super(2, continuation);
            this.blockPos = blockPos2;
            this.primaryBlockPos = primaryBlockPos2;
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
                                pos2 = this.primaryBlockPos;
                                try {
                                    item = scope;
                                    this.receiver = SpillingKt.nullOutSpilledVariable(receiver2);
                                    this.payload = pos;
                                    this.primaryPayload = pos2;
                                    this.secondaryPayload = SpillingKt.nullOutSpilledVariable(scope);
                                    this.label = 1;
                                    ex = GlaciteCommissionsMacroFeature.resolveGlaciteCommissionsMacroFeature(GlaciteCommissionsMacroFeature.INSTANCE, pos, this);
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
                                item = this.secondaryPayload;
                                pos2 = (BlockPos) this.primaryPayload;
                                pos = (BlockPos) this.payload;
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
                                CompletableDeferred alternatePayload2 = (CompletableDeferred) this.alternatePayload;
                                GlaciteCommissionsMacroAsyncTask secondaryPayload2 = (GlaciteCommissionsMacroAsyncTask) this.secondaryPayload;
                                Pair primaryPayload2 = (Pair) this.primaryPayload;
                                item = this.payload;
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
                            NebulaRuntime.processCompletionCallbackPrimary(new GlaciteCommissionsMacroAsyncTask.ComputeVeinPathTask(completableDeferred, pos2, pos, ((Pair) pair)));
                            this.receiver = SpillingKt.nullOutSpilledVariable(receiver2);
                            this.payload = SpillingKt.nullOutSpilledVariable(item);
                            this.primaryPayload = SpillingKt.nullOutSpilledVariable(pair);
                            this.secondaryPayload = SpillingKt.nullOutSpilledVariable(this);
                            this.alternatePayload = SpillingKt.nullOutSpilledVariable(completableDeferred);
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
                GlaciteCommissionsMacroFeature.setActiveJob(null);
            }
            return Unit.INSTANCE;
        }

        @Override
        public final Continuation create(Object obj, Continuation continuation) {
            GlaciteCommissionsMacroAsyncTask asyncTask = new GlaciteCommissionsMacroAsyncTask(this.blockPos, this.primaryBlockPos, continuation);
            asyncTask.receiver = obj;
            return asyncTask;
        }

        public final Object invokeSuspendBody(CoroutineScope scope, Continuation continuation) {
            return ((GlaciteCommissionsMacroAsyncTask) this.create(scope, continuation)).invokeSuspend(Unit.INSTANCE);
        }

        @Override
        public Object invoke(Object obj, Object obj2) {
            return this.invokeSuspendBody((CoroutineScope) obj, (Continuation) obj2);
        }

        public static final class ComputeVeinPathTask implements Runnable {

            public final CompletableDeferred completableDeferred;

            public final BlockPos blockPos;

            public final BlockPos primaryBlockPos;

            public final Pair pair;


            public ComputeVeinPathTask(CompletableDeferred completableDeferred2, BlockPos blockPos2, BlockPos primaryBlockPos2, Pair pair2) {
                this.completableDeferred = completableDeferred2;
                this.blockPos = blockPos2;
                this.primaryBlockPos = primaryBlockPos2;
                this.pair = pair2;
            }

            @Override
            public final void run() {
                CompletableDeferred completableDeferred2 = this.completableDeferred;
                if (GlaciteCommissionsMacroFeature.getActiveJob() != null) {
                    GlaciteCommissionsMacroFeature.setActiveJob(null);
                }
                completableDeferred2.complete(Unit.INSTANCE);
            }



}
    }
