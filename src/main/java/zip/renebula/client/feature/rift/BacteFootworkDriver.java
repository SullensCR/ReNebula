package zip.renebula.client.feature.rift;

import androidx.compose.runtime.Composer;
import androidx.compose.runtime.internal.ComposableLambdaKt;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Objects;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.ArrayDeque;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.text.MatchResult;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.Clock.System;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlin.time.Instant;
import kotlin.time.TimeMark;
import kotlin.time.TimeSource.Monotonic;
import kotlin.time.TimeSource.Monotonic.ValueTimeMark;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import zip.renebula.client.NebulaClient;
import zip.renebula.client.api.MacroTravelTask;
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
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.core.SkyblockMacroBase;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.FailsafeEvents.FailsafeTriggerEvent;
import zip.renebula.client.event.InputEvents.HandleKeybindsEvent;
import zip.renebula.client.event.PacketEvents.PacketProcessEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.combat.weapons.CombatTargetExtensions;
import zip.renebula.client.feature.combat.FireVeilController;
import zip.renebula.client.feature.combat.weapons.MeleeCombatStrategy;
import zip.renebula.client.feature.failsafes.detector.FailsafeWarpDetector;
import zip.renebula.client.feature.failsafes.detector.VelocityFailsafeFeature;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.feature.slayer.core.SlayerFootworkController;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.skills.RiftModule;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.skyblock.area.AreaRequirement;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.ActionBarStatsParser;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.ui.hud.core.HudComposeLocals;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.io.DesktopNotificationService;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.math.SpatialRegion;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.pathfinding.engine.SpatialTarget;
import zip.renebula.client.util.pathfinding.engine.SpatialTargetFactory;
import zip.renebula.client.util.pathfinding.walk.WalkPathExecutor;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.MovementController;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.PositionAim;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.rotation.human.RotationHandle;
import zip.renebula.client.util.rotation.core.RotationSettings;
import zip.renebula.client.util.rotation.core.ViewAim;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.feature.rift.bacte.BacteArenaGeometry;
import zip.renebula.client.feature.rift.bacte.BacteArenaOrbitController;
import zip.renebula.client.feature.rift.bacte.BacteArenaOverlayFeature;
import zip.renebula.client.feature.rift.bacte.BacteBlasterTracker;
import zip.renebula.client.feature.rift.bacte.BacteFightTracker;
import zip.renebula.client.feature.rift.bacte.BacteFloorClearanceCache;
import zip.renebula.client.feature.rift.bacte.BacteGlobowlStriker;
import zip.renebula.client.feature.rift.bacte.BacteHazardEvaluator;
import zip.renebula.client.feature.rift.bacte.BacteMacroHudOverlay;
import zip.renebula.client.feature.rift.bacte.BacteMoveCandidate;
import zip.renebula.client.feature.rift.bacte.BacteMovementPlanner;
import zip.renebula.client.feature.rift.bacte.BacteSafetyScorer;
import zip.renebula.client.feature.rift.bacte.BacteSlimeAvoidance;
import zip.renebula.client.feature.rift.bacte.BacteSlimecopterEvader;
import zip.renebula.client.feature.rift.bacte.BacteSlimecopterTracker;
import zip.renebula.client.feature.rift.bacte.BacteTelegraphTracker;
import zip.renebula.client.feature.rift.bacte.BacteTickClock;
import zip.renebula.client.feature.rift.bacte.BacteTuningConfig;
import zip.renebula.client.feature.rift.navigation.RiftReturnAction;
import zip.renebula.client.feature.rift.navigation.RiftWarpDestination;
import zip.renebula.client.feature.rift.navigation.RiftZone;

public final class BacteFootworkDriver {
      public static final BacteFootworkDriver INSTANCE = new BacteFootworkDriver();
      public static WalkPathExecutor.Controls component;
      public static boolean active;
      public static boolean currentActive;

      public final void updateFootworkDriver() {
         if (active) {
            MovementController.OverrideClientInput.INSTANCE.clearAllOverrides();
         }

         if (currentActive) {
            NebulaChatLogger.logText(BacteMacroFeature.INSTANCE.getMacroName(), "Footwork released the keys (reset)");
         }

         active = false;
         currentActive = false;
         component = null;
         BacteMovementPlanner.INSTANCE.processTarget();
         BacteSlimecopterEvader.INSTANCE.setSlimecopterEvader(false);
         BacteSlimecopterEvader.INSTANCE.updateSlimecopterEvader();
         BacteFloorClearanceCache.INSTANCE.resetClearanceCache();
      }

      public final boolean shouldFootworkDriver() {
         return BacteSlimecopterEvader.INSTANCE.isActive();
      }

      public final void setBacteMoveCandidate(BacteMoveCandidate bacteMoveCandidate) {
         boolean flag = this.canPosition(bacteMoveCandidate.getTargetPosition());
         WalkPathExecutor.Controls controls;
         if (flag) {
            BacteSafetyScorer bacteSafetyScorer = (BacteSafetyScorer)CollectionsKt.firstOrNull(bacteMoveCandidate.getItems());
            controls = BacteSlimecopterEvader.INSTANCE.resolveComponent(bacteMoveCandidate.getTargetPosition(), bacteSafetyScorer != null ? bacteSafetyScorer.getTargetPosition() : null);
         } else {
            controls = BacteMovementPlanner.INSTANCE.resolveTarget(bacteMoveCandidate);
         }

         component = controls;
      }

      public final boolean canPosition(Vec3 vec) {
         BacteHazardEvaluator.INSTANCE.refreshSnapshot();
         BacteSlimecopterEvader.INSTANCE.setPosition(vec);
         Integer count2 = BacteSlimecopterEvader.INSTANCE.getCount();
         int idx = this.shouldFootworkDriver() ? 16 : 12;
         boolean flag = BacteSlimecopterTracker.INSTANCE.hasDistanceHolder()
            && !BacteHazardEvaluator.INSTANCE.isIgnoreSlimecopterAndMinions()
            && (BacteSlimecopterEvader.INSTANCE.hasSlimecopterEvader() || count2 != null && count2 <= idx);
         if (flag && !this.shouldFootworkDriver()) {
            BacteMovementPlanner.INSTANCE.resetState();
         }

         BacteSlimecopterEvader.INSTANCE.setSlimecopterEvader(flag);
         return flag;
      }

      @Subscribe(
         priority = 4096
      )
      public final void onStart(ClientTickEvent.Start start) {
         component = null;
         if (active) {
            MovementController.OverrideClientInput.INSTANCE.clearAllOverrides();
            active = false;
         }
      }

      @Subscribe(
         priority = -40
      )
      public final void onPost(HandleKeybindsEvent.Post post) {
         if (active) {
            if (component != null) {
               component.processTarget();
            }
         }
      }

      public final void handleBacteMoveCandidate(BacteMoveCandidate bacteMoveCandidate, boolean flag) {
         WalkPathExecutor.Controls controls = BacteMovementPlanner.INSTANCE.resolveTarget(bacteMoveCandidate);
         if (flag) {
            component = controls;
         } else {
            LocalPlayer player = MinecraftAccessor.getPlayer();
            boolean matched = ((player != null) && (player.isSprinting())) && controls.getForward() > 0;
            WalkPathExecutor.Controls controls2 = matched
               ? WalkPathExecutor.Controls.copyWithDefaults(controls, 0, 0, false, false, false, false, 46, null)
               : WalkPathExecutor.Controls.copyWithDefaults(controls, 0, 0, false, false, false, false, 47, null);
            component = controls2.getForward() == 0 ? controls2.resolvePlayerPhysicsSimulator(SlayerFootworkController.COMPANION.getPosition()) : controls2;
         }
      }

      @Subscribe(
         priority = -40
      )
      public final void onStartAlt(ClientTickEvent.Start start) {
         WalkPathExecutor.Controls controls = component;
         if (controls != null != currentActive) {
            NebulaChatLogger.logText(BacteMacroFeature.INSTANCE.getMacroName(), controls != null ? "Footwork took the keys" : "Footwork released the keys");
         }

         currentActive = controls != null;
         if (controls != null) {
            controls.processTarget();
            active = true;
         }
      }

      public final void setBacteMoveCandidateNow(BacteMoveCandidate bacteMoveCandidate) {
         BacteHazardEvaluator.INSTANCE.refreshSnapshot();
         if (this.shouldFootworkDriver()) {
            BacteMovementPlanner.INSTANCE.resetState();
            BacteSlimecopterEvader.INSTANCE.setSlimecopterEvader(false);
         }

         WalkPathExecutor.Controls controls = BacteMovementPlanner.INSTANCE.resolveTarget(bacteMoveCandidate);
         component = BacteSlimecopterEvader.INSTANCE.isSlimecopterEvader() ? WalkPathExecutor.Controls.copyWithDefaults(controls, 0, 0, true, false, false, false, 59, null) : controls;
      }

      public final void setComponent(WalkPathExecutor.Controls controls) {
         component = controls;
      }

      public static void handleBacteFootworkDriver(BacteFootworkDriver bacteFootworkDriver, BacteMoveCandidate bacteMoveCandidate, boolean flag, int idx, Object obj) {
         if ((idx & 2) != 0) {
            flag = true;
         }

         bacteFootworkDriver.handleBacteMoveCandidate(bacteMoveCandidate, flag);
      }

      public final void setPosition(Vec3 vec) {
         component = BacteSlimecopterEvader.resolveComponent(BacteSlimecopterEvader.INSTANCE, vec, null, 2, null);
      }
   }
