package zip.renebula.client.feature.mining;

import androidx.compose.runtime.Composer;
import androidx.compose.runtime.MutableState;
import androidx.compose.runtime.State;
import androidx.compose.runtime.internal.ComposableLambdaKt;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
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
import kotlin.comparisons.ComparisonsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.FunctionReferenceImpl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.jvm.internal.Ref.ObjectRef;
import kotlin.jvm.internal.Reflection;
import kotlin.random.Random;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.MatchResult;
import kotlin.text.MatchResult.Destructured;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlinx.coroutines.CoroutineScope;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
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
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.combat.core.CombatStrategy;
import zip.renebula.client.feature.combat.weapons.CombatTarget;
import zip.renebula.client.feature.combat.weapons.CombatTargetExtensions;
import zip.renebula.client.feature.combat.weapons.CombatTargetFinder;
import zip.renebula.client.feature.combat.FireVeilController;
import zip.renebula.client.feature.combat.weapons.MeleeCombatStrategy;
import zip.renebula.client.feature.misc.general.JerryHandlerFeature;
import zip.renebula.client.feature.misc.general.PrimalFearHandlerFeature;
import zip.renebula.client.feature.routes.engine.MultiRoute;
import zip.renebula.client.feature.routes.engine.RouteBase;
import zip.renebula.client.feature.routes.engine.RouteExecutor;
import zip.renebula.client.feature.routes.waypoint.RouteWaypoint;
import zip.renebula.client.feature.routes.engine.WarpRoute;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.mining.DwarvenCommissionsModule;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.skyblock.area.AreaRequirement;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.tab.TabListManager;
import zip.renebula.client.ui.hud.core.HudComposeLocals;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.inventory.HotbarSwapManager;
import zip.renebula.client.util.kotlin.ComposeStateUtils;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.pathfinding.grid.BlockPathTarget;
import zip.renebula.client.util.pathfinding.etherwarp.EtherwarpExecutorTask;
import zip.renebula.client.util.pathfinding.engine.MacroTravelSettings;
import zip.renebula.client.util.pathfinding.grid.PathGeometryHelper;
import zip.renebula.client.util.pathfinding.search.PathResult;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.pathfinding.engine.SpatialTarget;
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
import zip.renebula.client.util.world.WorldUtils;
import zip.renebula.client.util.world.BlockQueryUtil;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.feature.mining.block.ConfigurableBlockSelector;
import zip.renebula.client.feature.mining.block.MiningBlock;
import zip.renebula.client.feature.mining.block.MiningBlockPresets;
import zip.renebula.client.feature.mining.block.MiningBlockScorer;
import zip.renebula.client.feature.mining.commissions.DwarvenCommissionsHud;
import zip.renebula.client.feature.mining.commissions.DwarvenMineLocations;
import zip.renebula.client.feature.mining.commissions.GoldenGoblinCombatTask;
import zip.renebula.client.feature.mining.core.MiningStatsFetcher;
import zip.renebula.client.feature.mining.core.MiningTargetController;
import zip.renebula.client.feature.mining.core.PickaxeAbilityManager;
import zip.renebula.client.feature.mining.hotm.HotmPlannerConfig;
import zip.renebula.client.feature.mining.vein.solver.VeinClaimCache;
import zip.renebula.client.feature.mining.vein.solver.VeinContestTracker;

public final class GoingToTask extends SuspendLambda implements Function2<Object, Object, Object> {

        public int label;

        public Object receiver;

        public final Collection collection;

        public final Vec3 position;

        public final Vec3 primaryPosition;

        public final int count;

        public GoingToTask(Collection collection2, Vec3 position2, Vec3 primaryPosition2, int count2, Continuation continuation) {
            super(2, continuation);
            this.collection = collection2;
            this.position = position2;
            this.primaryPosition = primaryPosition2;
            this.count = count2;
        }

        @Override
        public final Object invokeSuspend(Object obj) {
            int idx = 0;
            int index = 0;
            CoroutineScope receiver2 = (CoroutineScope) this.receiver;
            switch(this.label) {
                case 0:
                    ResultKt.throwOnFailure(obj);
                    boolean flag = false;
                    ObjectRef objectRef = new ObjectRef();
                    Iterable collection2 = this.collection;
                    Vec3 position2 = this.position;
                    boolean matched = false;
                    Iterator it = collection2.iterator();
                    if (!it.hasNext()) {
                        throw new NoSuchElementException();
                    } else {
                        Object item = it.next();
                        Object item2;
                        if (!it.hasNext()) {
                            item2 = item;
                        } else {
                            label75: {
                                Entry entry = (Entry) item;
                                item2 = PathfindingEngine.resolveWalkRoute(PathfindingEngine.INSTANCE, position2, WorldUtils.topCenterOf((BlockPos) entry.getValue()), DurationKt.toDuration(50, DurationUnit.MILLISECONDS), null, null, false, false, 88, null);
                                if (item2 != null) {
                                    List keynodes = ((PathResult)(item2)).getKeynodes();
                                    if (keynodes != null) {
                                        idx = keynodes.size();
                                        break label75;
                                    }
                                }
                                flag = true;
                                idx = 0;
                            }
                            int index2 = idx;
                            do {
                                Object item3;
                                label67: {
                                    item3 = it.next();
                                    Entry entry2 = (Entry) item3;
                                    item2 = PathfindingEngine.resolveWalkRoute(PathfindingEngine.INSTANCE, position2, WorldUtils.topCenterOf((BlockPos) entry2.getValue()), DurationKt.toDuration(50, DurationUnit.MILLISECONDS), null, null, false, false, 88, null);
                                    if (item2 != null) {
                                        List keynodes2 = ((PathResult)(item2)).getKeynodes();
                                        if (keynodes2 != null) {
                                            index = keynodes2.size();
                                            break label67;
                                        }
                                    }
                                    flag = true;
                                    index = 0;
                                }
                                int index3 = index;
                                if (index2 > index3) {
                                    item = item3;
                                    index2 = index3;
                                }
                            } while (it.hasNext());
                            item2 = item;
                        }
                        objectRef.element = item2;
                        if (flag) {
                            collection2 = this.collection;
                            position2 = this.primaryPosition;
                            matched = false;
                            it = collection2.iterator();
                            if (!it.hasNext()) {
                                throw new NoSuchElementException();
                            }
                            item = it.next();
                            if (!it.hasNext()) {
                                item2 = item;
                            } else {
                                Entry entry3 = (Entry) item;
                                double value = WorldUtils.distanceFromCorner((BlockPos) entry3.getValue(), position2);
                                do {
                                    Object item4 = it.next();
                                    Entry entry4 = (Entry) item4;
                                    double value2 = WorldUtils.distanceFromCorner((BlockPos) entry4.getValue(), position2);
                                    if (Double.compare(value, value2) > 0) {
                                        item = item4;
                                        value = value2;
                                    }
                                } while (it.hasNext());
                                item2 = item;
                            }
                            objectRef.element = item2;
                        }
                        NebulaRuntime.processCompletionCallbackSecondary(((Runnable) () -> GoingToTask.processCount(this.count, objectRef)));
                        return Unit.INSTANCE;
                    }
                default:
                    throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
            }
        }

        @Override
        public final Continuation create(Object obj, Continuation continuation) {
            GoingToTask goingToTask = new GoingToTask(this.collection, this.position, this.primaryPosition, this.count, continuation);
            goingToTask.receiver = obj;
            return goingToTask;
        }

        public final Object invokeSuspendBody(CoroutineScope scope, Continuation continuation) {
            return ((GoingToTask) this.create(scope, continuation)).invokeSuspend(Unit.INSTANCE);
        }

        public static final void processCount(int idx, ObjectRef objectRef) {
            if (idx == DwarvenCommissionsMacroFeature.getExtendedCount()) {
                DwarvenCommissionsMacroFeature.setSecondaryEnabled(false);
                DwarvenCommissionsMacroFeature.setSelectedEmissaryName((String) ((Entry) objectRef.element).getKey());
                NebulaChatLogger.processText(DwarvenCommissionsMacroFeature.INSTANCE.getMacroName(), "Going to emissary " + DwarvenCommissionsMacroFeature.getPrimaryFlowSentinel() + "...");
            }
        }

        @Override
        public Object invoke(Object obj, Object obj2) {
            return this.invokeSuspendBody((CoroutineScope) obj, (Continuation) obj2);
        }
    }
