package zip.renebula.client.feature.combat;

import androidx.compose.runtime.Composer;
import androidx.compose.runtime.MutableState;
import androidx.compose.runtime.State;
import androidx.compose.runtime.internal.ComposableLambdaKt;
import androidx.compose.runtime.internal.StabilityInferred;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import kotlin.NoWhenBranchMatchedException;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.collections.ArraysKt;
import kotlin.collections.CollectionsKt;
import kotlin.collections.SetsKt;
import kotlin.comparisons.ComparisonsKt;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.intrinsics.IntrinsicsKt;
import kotlin.coroutines.jvm.internal.SuspendLambda;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.jvm.internal.MutablePropertyReference1Impl;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import kotlin.text.StringsKt;
import kotlin.time.Clock.System;
import kotlin.time.Duration;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlin.time.Instant;
import kotlinx.coroutines.CoroutineScope;
import kotlinx.serialization.json.JsonElementBuildersKt;
import kotlinx.serialization.json.JsonObjectBuilder;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import zip.renebula.client.assets.IconSource;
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
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.core.SkyblockMacroBase;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.SkyBlockEvents.HypixelMobSpawnEvent;
import zip.renebula.client.event.PacketEvents.PacketEvent;
import zip.renebula.client.event.FailsafeEvents.PlayerDeathFailsafeEvent;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.feature.misc.general.JerryHandlerFeature;
import zip.renebula.client.feature.misc.general.PrimalFearHandlerFeature;
import zip.renebula.client.feature.routes.engine.IslandRoute;
import zip.renebula.client.feature.visuals.hud.LagDetectorFeature;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.combat.DianaModule;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.network.telemetry.NebulaTelemetryClient;
import zip.renebula.client.network.telemetry.ServerPingTracker;
import zip.renebula.client.skyblock.area.AreaRequirement;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.wardrobe.LoadoutSwapperTask;
import zip.renebula.client.skyblock.wardrobe.WardrobeSwapperTask;
import zip.renebula.client.ui.hud.core.HudComposeLocals;
import zip.renebula.client.util.entity.HypixelMobTracker;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.inventory.HotbarSwapManager;
import zip.renebula.client.util.io.DesktopNotificationService;
import zip.renebula.client.util.kotlin.ClientCoroutineScope;
import zip.renebula.client.util.kotlin.ComposeStateUtils;
import zip.renebula.client.util.kotlin.CoroutineUtils;
import zip.renebula.client.util.kotlin.KotlinReflectBridge;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.pathfinding.walk.JumpTrajectorySimulator;
import zip.renebula.client.util.pathfinding.engine.MacroTravelSettings;
import zip.renebula.client.util.pathfinding.NativePathfinderBridge;
import zip.renebula.client.util.pathfinding.search.PathPlanner;
import zip.renebula.client.util.pathfinding.engine.PathTravelModes;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.pathfinding.engine.PathfindingMapCache;
import zip.renebula.client.util.pathfinding.engine.SpatialTarget;
import zip.renebula.client.util.pathfinding.engine.SpatialTargetFactory;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.MovementController;
import zip.renebula.client.util.render.WorldRender3D;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.BlockAim;
import zip.renebula.client.util.rotation.core.ExactAim;
import zip.renebula.client.util.rotation.human.IdleLookHandle;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.rotation.human.RotationHandle;
import zip.renebula.client.util.rotation.core.RotationSettings;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.BlockQueryUtil;
import zip.renebula.client.util.world.RaycastUtil;
import zip.renebula.client.util.world.WorldUtils;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.feature.combat.core.CombatStrategy;
import zip.renebula.client.feature.combat.core.MinosHunterCaptureHandler;
import zip.renebula.client.feature.combat.core.StrafeCombatStrategy;
import zip.renebula.client.feature.combat.core.WitherImpactController;
import zip.renebula.client.feature.combat.diana.DianaFlareManager;
import zip.renebula.client.feature.combat.diana.DianaIronBlockDodger;
import zip.renebula.client.feature.combat.diana.DianaMacroHudOverlay;
import zip.renebula.client.feature.combat.diana.DianaPowerOrbManager;
import zip.renebula.client.feature.combat.diana.DianaUtilityItemManager;
import zip.renebula.client.feature.combat.healing.HealingPolicy;
import zip.renebula.client.feature.combat.healing.HealingSettings;
import zip.renebula.client.feature.combat.weapons.BowWeaponHandler;
import zip.renebula.client.feature.combat.weapons.CombatTarget;
import zip.renebula.client.feature.combat.weapons.CombatTargetExtensions;
import zip.renebula.client.feature.combat.weapons.MeleeCombatStrategy;
import zip.renebula.client.feature.combat.weapons.StraightLineWeaponHandler;

public final class DianaAirborneAotvHelper {

       public static final DianaAirborneAotvHelper INSTANCE = new DianaAirborneAotvHelper();

       public static final CooldownTimer timeoutTimer = new CooldownTimer(DurationKt.toDuration(1, DurationUnit.SECONDS));

       public static BowWeaponHandler.TargetMotionTracker component;

       public static int selectedIndex = -1;

       public static int activeSelectedIndex = -1;

       public static int currentSelectedIndex = -1;

       public final boolean canLivingEntity(LivingEntity livingEntity2, boolean flag) {
           BowWeaponHandler.TargetMotionTracker targetMotionTracker = null;
           LocalPlayer player = MinecraftAccessor.getPlayer();
           if (player == null) {
               return false;
           } else {
               LocalPlayer player2 = player;
               if (currentSelectedIndex >= 0) {
                   int idx = player2.tickCount - currentSelectedIndex;
                   if (idx < 1) {
                       return true;
                   }
                   this.shouldAirborneAotv();
                   if (idx <= 2) {
                       return true;
                   }
                   if (player2.onGround() || idx > 40) {
                       currentSelectedIndex = -1;
                       MovementController.OverrideClientInput.setOverridesDefault(MovementController.OverrideClientInput.INSTANCE, null, null, null, null, null, null, null, 111, null);
                   }
               }
               if (flag && CooldownTimer.hasElapsedWithDefaults(timeoutTimer, false, 1, null) && currentSelectedIndex < 0) {
                   String[] strs = new String[] { "ASPECT_OF_THE_VOID", "ASPECT_OF_THE_END" };
                   Integer intVal = SkyBlockMenuHelper.INSTANCE.resolveCount(strs);
                   if (intVal == null) {
                       return this.shouldAirborneAotv();
                   } else {
                       int index;
                       label109: {
                           index = intVal;
                           if (component != null) {
                               BowWeaponHandler.TargetMotionTracker targetMotionTracker2 = component;
                               targetMotionTracker = targetMotionTracker2.getEntity() == livingEntity2 ? targetMotionTracker2 : null;
                               if (targetMotionTracker != null) {
                                   break label109;
                               }
                           }
                           BowWeaponHandler.TargetMotionTracker targetMotionTracker3 = new BowWeaponHandler.TargetMotionTracker(livingEntity2);
                           component = targetMotionTracker3;
                           targetMotionTracker = targetMotionTracker3;
                       }
                       BowWeaponHandler.TargetMotionTracker targetMotionTracker4 = targetMotionTracker;
                       targetMotionTracker4.update(player2.tickCount);
                       if (!(targetMotionTracker4.getInterpolatedPos().y - player2.getY() <= 3.0) && !(livingEntity2.getDeltaMovement().y > 0.0) && (selectedIndex >= 0 || player2.onGround())) {
                           double value = ServerPingTracker.INSTANCE.getDistancePrimary() / 50.0 + (double) Math.min(targetMotionTracker4.getTicksSinceMove(), targetMotionTracker4.getUpdateIntervalTicks()) + 1.0;
                           Vec3 vec = targetMotionTracker4.predictPosition(value);
                           AABB boundingBoxAt = targetMotionTracker4.getBoundingBoxAt(new Vec3(vec.x, targetMotionTracker4.getInterpolatedPos().y + livingEntity2.getDeltaMovement().y * value, vec.z));
                           Rotation rotation = Rotation.Companion.invokeWithDefaultsSecondary(Rotation.COMPANION, boundingBoxAt.getCenter(), null, 2, null);
                           int teleportDistance = PathPlanner.INSTANCE.getTeleportDistance();
                           if (!this.isPosition(player2.position(), rotation, teleportDistance, boundingBoxAt)) {
                               return this.shouldAirborneAotv();
                           } else {
                               if (selectedIndex < 0) {
                                   selectedIndex = player2.tickCount;
                                   FireVeilController.INSTANCE.stopIfRunning();
                                   HotbarSlotStack.invokeWithDefaults(HotbarSlotStack.INSTANCE, index, "diana-aotv", null, 4, null);
                                   activeSelectedIndex = index;
                                   String macroName2 = DianaMacroFeature.INSTANCE.getMacroName();
                                   String str = "%.1f";
                                   Object[] objs = new Object[] { targetMotionTracker4.getInterpolatedPos().y - player2.getY() };
                                   NebulaChatLogger.logText(macroName2, "AOTV to the mob in the air, " + String.format(str, objs) + " blocks up");
                               }
                               if (player2.tickCount - selectedIndex > 20) {
                                   timeoutTimer.reset();
                                   return this.shouldAirborneAotv();
                               } else {
                                   MovementController.OverrideClientInput.setOverridesDefault(MovementController.OverrideClientInput.INSTANCE, null, null, null, null, null, false, null, 95, null);
                                   RotationController.invokeWithDefaults(RotationController.INSTANCE, new ExactAim(rotation), new AimSettings(0.3), false, 4, null);
                                   if (!player2.isShiftKeyDown() && player2.getInventory().getSelectedSlot() == index && this.isPosition(player2.position(), Rotation.COMPANION.getRotationSecondary(), teleportDistance, boundingBoxAt)) {
                                       InputController.INSTANCE.rightClick();
                                       currentSelectedIndex = player2.tickCount;
                                       timeoutTimer.reset();
                                       MovementController.OverrideClientInput.setOverridesDefault(MovementController.OverrideClientInput.INSTANCE, null, null, null, null, false, null, null, 111, null);
                                       return true;
                                   } else {
                                       return true;
                                   }
                               }
                           }
                       } else {
                           return this.shouldAirborneAotv();
                       }
                   }
               } else {
                   return this.shouldAirborneAotv();
               }
           }
       }

       private boolean isPosition(Vec3 vec, Rotation rotation, int idx, AABB bounds) {
           Vec3 vec2 = NativePathfinderBridge.INSTANCE.raycastTeleportPoint(vec, 1.62, rotation, idx);
           if (vec2 == null) {
               return false;
           } else {
               Vec3 vec3 = vec2;
               return !(bounds.distanceToSqr(vec3.add(0.0, 1.62, 0.0)) > 9.0) && (!JumpTrajectorySimulator.INSTANCE.isWorldLevelPrimary(MinecraftAccessor.getLevel(), AABB.ofSize(vec3.add(0.0, 0.9, 0.0), 0.1, 1.8, 0.1)));
           }
       }

       private boolean shouldAirborneAotv() {
           if (activeSelectedIndex >= 0) {
               HotbarSlotStack.INSTANCE.processCount(activeSelectedIndex, "diana-aotv");
               activeSelectedIndex = -1;
           }
           if (selectedIndex >= 0) {
               selectedIndex = -1;
               MovementController.OverrideClientInput.setOverridesDefault(MovementController.OverrideClientInput.INSTANCE, null, null, null, null, null, null, null, 95, null);
           }
           return false;
       }

       public final void updateAirborneAotv() {
           this.shouldAirborneAotv();
           component = null;
           if (currentSelectedIndex >= 0) {
               MovementController.OverrideClientInput.setOverridesDefault(MovementController.OverrideClientInput.INSTANCE, null, null, null, null, null, null, null, 111, null);
           }
           currentSelectedIndex = -1;
       }
   }
