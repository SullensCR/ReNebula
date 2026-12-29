package zip.renebula.client.feature.slayer;

import androidx.compose.runtime.MutableState;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Pair;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.IntIterator;
import kotlin.collections.MapsKt;
import kotlin.collections.SetsKt;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Ref.BooleanRef;
import kotlin.random.Random;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.sequences.SequencesKt;
import kotlin.text.MatchResult;
import kotlin.text.Regex;
import kotlin.text.StringsKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlinx.serialization.json.JsonElementBuildersKt;
import kotlinx.serialization.json.JsonObjectBuilder;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team.Visibility;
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
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.core.SkyblockMacroBase;
import zip.renebula.client.core.TickScheduler;
import zip.renebula.client.event.ChatEvents.ChatEvent;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.event.DungeonAndMacroEvents.MacroLifecycleEvent;
import zip.renebula.client.event.InputEvents.PlayerInteractionEvent;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.combat.healing.AutoHealPolicy;
import zip.renebula.client.feature.combat.weapons.BowWeaponHandler;
import zip.renebula.client.feature.combat.core.CombatPreset;
import zip.renebula.client.feature.combat.core.CombatStrategy;
import zip.renebula.client.feature.combat.weapons.CombatTarget;
import zip.renebula.client.feature.combat.weapons.CombatTargetExtensions;
import zip.renebula.client.feature.combat.FireVeilController;
import zip.renebula.client.feature.combat.healing.HealingItemParser;
import zip.renebula.client.feature.combat.healing.HealingItemType;
import zip.renebula.client.feature.combat.healing.HealingPolicy;
import zip.renebula.client.feature.combat.weapons.MeleeCombatStrategy;
import zip.renebula.client.feature.combat.core.WitherImpactController;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.feature.misc.general.AutoSellFeature;
import zip.renebula.client.feature.misc.general.PrimalFearHandlerFeature;
import zip.renebula.client.feature.routes.engine.RouteExecutor;
import zip.renebula.client.model.MacroInterruptType;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.combat.SlayerModule;
import zip.renebula.client.network.http.HypixelElectionService;
import zip.renebula.client.network.telemetry.MacroStatsTracker;
import zip.renebula.client.network.telemetry.NebulaTelemetryClient;
import zip.renebula.client.skyblock.area.AreaRequirement;
import zip.renebula.client.skyblock.area.SkyblockRealm;
import zip.renebula.client.skyblock.item.ArrowQuiverRefillTask;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.wardrobe.LoadoutSwapperTask;
import zip.renebula.client.skyblock.wardrobe.WardrobeSwapperTask;
import zip.renebula.client.ui.hud.overlay.ToastNotificationManager;
import zip.renebula.client.util.entity.HypixelMobTracker;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.inventory.InventoryTaskManager;
import zip.renebula.client.util.io.DesktopNotificationService;
import zip.renebula.client.util.kotlin.ComposeStateUtils;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.math.SpatialRegion;
import zip.renebula.client.util.pathfinding.walk.JumpTrajectorySimulator;
import zip.renebula.client.util.pathfinding.engine.MacroTravelSettings;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.pathfinding.engine.PathfindingMapCache;
import zip.renebula.client.util.pathfinding.engine.SpatialTarget;
import zip.renebula.client.util.pathfinding.engine.SpatialTargetFactory;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.KeyMovementController;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.rotation.core.AimSettings;
import zip.renebula.client.util.rotation.core.PositionAim;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.rotation.human.RotationHandle;
import zip.renebula.client.util.rotation.core.RotationSettings;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.RaycastUtil;
import zip.renebula.client.util.world.WorldUtils;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.scores.Team;
import zip.renebula.client.feature.slayer.core.HotbarHeal;
import zip.renebula.client.feature.slayer.core.MaddoxSettings;
import zip.renebula.client.feature.slayer.core.MaddoxTarget;
import zip.renebula.client.feature.slayer.core.SlayerBossMatcher;
import zip.renebula.client.feature.slayer.core.SlayerBossType;
import zip.renebula.client.feature.slayer.core.SlayerCleaveHelper;
import zip.renebula.client.feature.slayer.core.SlayerConsumableRestocker;
import zip.renebula.client.feature.slayer.core.SlayerMainFeature;
import zip.renebula.client.feature.slayer.core.SlayerQuestStage;
import zip.renebula.client.feature.slayer.core.SlayerShurikenHandler;
import zip.renebula.client.feature.slayer.core.SlayerShurikenSwapper;
import zip.renebula.client.feature.slayer.core.SlayerTapHandler;
import zip.renebula.client.feature.slayer.core.TwilightArrowPoisonManager;
import zip.renebula.client.feature.slayer.hud.PowerOrbAreaTracker;
import zip.renebula.client.feature.slayer.hud.SlayerBossEntityTracker;
import zip.renebula.client.feature.slayer.hud.SlayerMinibossTracker;
import zip.renebula.client.feature.slayer.inferno.InfernoVanquisherWatcher;

/** Extracted helper routines for {@link AbstractSlayerMacro}. */
final class AbstractSlayerMacroTasks {
    private AbstractSlayerMacroTasks() {}

    static void onReceive(AbstractSlayerMacro self, ChatEvent.Receive receive) {
        String str = NebulaRuntime.parseTextSecondary(receive.getMessage().getString());
        if (str.startsWith("You cannot afford to start this quest")) {
            SkyBlockMenuHelper.INSTANCE.updateBlockMenu();
            NebulaChatLogger.valueWithDefaults("/hub", false, 2, null);
            String text = "You cannot afford to start this quest!";
            DesktopNotificationService.INSTANCE.processText(self.getMacroName(), text);
            NebulaChatLogger.processTextSecondary(self.getMacroName(), text);
            MacroLifecycleManager.INSTANCE.scheduleMacroTransition(self, MacroLifecycleManager.Mode.ERROR);
            JsonObjectBuilder jsonObjectBuilder = new JsonObjectBuilder();
            String text2 = "SLAYER_MACRO_FAILURE";
            JsonElementBuildersKt.put(jsonObjectBuilder, "reason", text);
            NebulaTelemetryClient.INSTANCE.sendTelemetryPayload(text2, jsonObjectBuilder.build());
        } else {
            if (str.contains("Next LVL in ")) {
                MatchResult match = KotlinStringUtils.regexFind(self.pattern, str);
                if (match != null) {
                    List groups = match.getGroupValues();
                    if (groups != null) {
                        String text3 = (String) groups.get(1);
                        if (text3 != null) {
                            String text4 = text3.replace(",", "");
                            if (text4 != null) {
                                Double parsedDouble = StringsKt.toDoubleOrNull(text4);
                                if (parsedDouble != null) {
                                    double value = parsedDouble.doubleValue();
                                    self.xPLeft.applyDistancePrimary(value);
                                }
                            }
                        }
                    }
                }
            }
            if (StringsKt.trim(str).toString().startsWith("\u2620 You ")) {
                self.deaths.applyDistance(1.0);
            }
            if (str.startsWith("[Important] This server will restart soon") && self.getSlayerDimension() == SkyblockRealm.OVERWORLD) {
                NebulaChatLogger.processText(self.getMacroName(), "The server is restarting, swapping lobby.");
                SkyblockMacroBase.swapLobbyWithDefaults(self, null, null, null, 7, null);
            } else if (!str.contains(":")) {
                if (str.contains("Visit Maddox in the Hub's tavern to complete Slayer quests!")) {
                    if (self.entity != null) {
                        LivingEntity entity2 = self.entity;
                        NebulaChatLogger.logText(self.getMacroName(), "Adding " + entity2.getName().getString() + " to ignore list.");
                        self.cache.put(entity2, Unit.INSTANCE);
                        self.entity = null;
                        FireVeilController.INSTANCE.stopTask();
                    }
                } else if (Objects.equals(str, "Auto-Slayer: You could not afford to start another quest!")) {
                    NebulaChatLogger.processTextSecondary(self.getMacroName(), "Unable to start new slayer quest!");
                    MacroLifecycleManager.INSTANCE.scheduleMacroTransition(self, MacroLifecycleManager.Mode.ERROR);
                } else if (Objects.equals(str, "You haven't unlocked this fast travel destination!")) {
                    NebulaChatLogger.processTextSecondary(self.getMacroName(), "Warp not unlocked! Disabling fast travel to this location!");
                    MacroLifecycleManager.INSTANCE.scheduleMacroTransition(self, MacroLifecycleManager.Mode.ERROR);
                }
            }
        }
    }

    static Vec3 transformVec(AbstractSlayerMacro self, Vec3 vec2) {
        Iterable hazardAvoidanceZones = self.getHazardAvoidanceZones();
        Collection list = new ArrayList(CollectionsKt.collectionSizeOrDefault(hazardAvoidanceZones, 10));
        for (Object item : hazardAvoidanceZones) {
            Vec3i vec3i = (Vec3i) item;
            list.add(Vec3.atBottomCenterOf(vec3i));
        }
        List list2 = (List) list;
        if (list2.isEmpty()) {
            return null;
        } else {
            AbstractSlayerMacro abstractSlayerMacro = self;
            int idx;
            if (self.countPrimary < 0) {
                hazardAvoidanceZones = CollectionsKt.getIndices(list2);
                Iterator it = hazardAvoidanceZones.iterator();
                if (!it.hasNext()) {
                    throw new NoSuchElementException();
                }
                int index = ((IntIterator) it).nextInt();
                int index2;
                if (!it.hasNext()) {
                    index2 = index;
                } else {
                    int index3 = 0;
                    double distSq = ((Vec3) list2.get(index)).distanceToSqr(vec2);
                    do {
                        index3 = ((IntIterator) it).nextInt();
                        double distSq2 = ((Vec3) list2.get(index3)).distanceToSqr(vec2);
                        if (Double.compare(distSq, distSq2) > 0) {
                            index = index3;
                            distSq = distSq2;
                        }
                    } while (it.hasNext());
                    index2 = index;
                }
                int index4 = index2;
                abstractSlayerMacro = self;
                idx = index4;
            } else {
                idx = (self.countPrimary + 1) % list2.size();
            }
            abstractSlayerMacro.countPrimary = idx;
            return (Vec3) list2.get(self.countPrimary);
        }
    }

    static CombatStrategy selectCombatStance(AbstractSlayerMacro self, LivingEntity livingEntity) {
        if (self.isAutoHealEnabled() && self.isTargetBossEntity(livingEntity)) {
            return switch(SlayerMainFeature.INSTANCE.getKillingMiniBossWeaponType()) {
                case 0 ->
                    (CombatStrategy) self.jumpPrimary;
                case 1 ->
                    (CombatStrategy) self.contextFallback;
                case 2 ->
                    (CombatStrategy) self.witherImpactPrimary;
                default ->
                    throw new IllegalStateException("Invalid mini boss weapon type selected");
            };
        } else {
            return switch(SlayerMainFeature.INSTANCE.getKillingMobsWeaponType()) {
                case 0 ->
                    (CombatStrategy) self.jump;
                case 1 ->
                    (CombatStrategy) self.contextSecondary;
                case 2 ->
                    (CombatStrategy) self.witherImpact;
                default ->
                    throw new IllegalStateException("Invalid weapon type selected");
            };
        }
    }

    static Integer getIndex(AbstractSlayerMacro self) {
        if (self.mode == AbstractSlayerMacro.Mode.UseItems && self.tickCounter <= 0) {
            Iterable intRange = new IntRange(0, 8);
            Iterator it = intRange.iterator();
            Object obj;
            obj = null;
            while (it.hasNext()) {
                Object item = it.next();
                int idx = ((Number) item).intValue();
                String str = SkyBlockItemUtils.resolveText(MinecraftAccessor.getPlayer().getInventory().getItem(idx));
                if (self.itemsPrimary.contains(str) && !self.lookupMap.containsKey(str)) {
                    obj = item;
                    break;
                }
            }
            return (Integer) obj;
        } else {
            return null;
        }
    }

    static void processAbstractSlayerMacroCached(AbstractSlayerMacro abstractSlayerMacro) {
        if (abstractSlayerMacro.entity != null) {
            LivingEntity entity2 = abstractSlayerMacro.entity;
            if (!MinecraftAccessor.getPlayer().onGround()) {
                FireVeilController.INSTANCE.stopTask();
            } else {
                label42: {
                    SlayerBossMatcher entry = SlayerQuestTracker.INSTANCE.getEntry();
                    if ((entry != null) && (entry.isMinibossEntity(entity2))) {
                        Integer ifPresent = (Integer) abstractSlayerMacro.cachePrimary.getIfPresent(entity2);
                        int idx = (ifPresent != null ? ifPresent : 0) + 1;
                        if (idx < 5) {
                            abstractSlayerMacro.cachePrimary.put(entity2, idx);
                            FireVeilController.INSTANCE.stopTask();
                            break label42;
                        }
                    }
                    abstractSlayerMacro.cache.put(entity2, Unit.INSTANCE);
                }
            }
        }
        abstractSlayerMacro.clearRuntimeState();
    }

    static void processAbstractSlayerMacroActive(AbstractSlayerMacro abstractSlayerMacro) {
        if (abstractSlayerMacro.entity != null) {
            LivingEntity livingEntity;
            String str;
            String text;
            label19: {
                livingEntity = abstractSlayerMacro.entity;
                text = SlayerModule.INSTANCE.getModuleName();
                Component customName = livingEntity.getCustomName();
                if (customName != null) {
                    str = customName.getString();
                    if (str != null) {
                        break label19;
                    }
                }
                str = livingEntity.getName().getString();
            }
            NebulaChatLogger.processTextSecondary(text, "Failed to kill target " + str + ", adding to ignore list.");
            abstractSlayerMacro.cache.put(livingEntity, Unit.INSTANCE);
        }
        abstractSlayerMacro.clearRuntimeState();
    }

    static void updateStateCached(AbstractSlayerMacro self) {
        if (self.vecFallback == null) {
            self.transitionSlayerPhase(AbstractSlayerMacro.Phase.SpawnBoss);
        } else {
            Vec3 vecFallback2 = self.vecFallback;
            Vec3 vec2 = MobHeadTextureUtil.transformVec(vecFallback2).add(0.0, 1.4, 0.0);
            Rotation rotation = Rotation.Companion.invokeWithDefaultsSecondary(Rotation.COMPANION, vec2, null, 2, null);
            Vec3 eyePosition = MinecraftAccessor.getPlayer().getEyePosition();
            double value = RangesKt.coerceIn(0.5 + (eyePosition.distanceTo(vecFallback2) - 2.0) / 5.5 * 0.5, 0.5, 1.0);
            self.contextExtra = RotationController.invokeWithDefaults(RotationController.INSTANCE, new PositionAim(vec2), new AimSettings(SlayerMainFeature.INSTANCE.getRotationDurationMultiplier().doubleValue() * value), false, 4, null);
            double horizDist = WorldUtils.horizontalDistance(eyePosition, vecFallback2);
            if (horizDist > 2.5) {
                KeyMovementController.moveAlongYawDefault(AbstractSlayerMacro.SlayerMacroHelpers.getMOVEMENT_CONTROLLER(), rotation.getYaw(), MinecraftAccessor.getPlayer().getYRot(), false, self.count > 0, false, 20, null);
            } else {
                InputController.INSTANCE.releaseMovementKeys();
                KeyMovementController.applyKeyStatesDefault(AbstractSlayerMacro.SlayerMacroHelpers.getMOVEMENT_CONTROLLER(), null, null, null, null, null, self.count > 0, null, 95, null);
            }
        }
    }

    static void processVillager(Villager villager2, AbstractSlayerMacro abstractSlayerMacro) {
        String str;
        String text;
        label15: {
            text = SlayerModule.INSTANCE.getModuleName();
            Component customName = villager2.getCustomName();
            if (customName != null) {
                str = customName.getString();
                if (str != null) {
                    break label15;
                }
            }
            str = villager2.getName().getString();
        }
        NebulaChatLogger.processTextSecondary(text, "Failed to kill Jerry target " + str + ", adding to ignore list.");
        abstractSlayerMacro.cache.put(villager2, Unit.INSTANCE);
        abstractSlayerMacro.clearRuntimeState();
    }

    static void processAbstractSlayerMacro(AbstractSlayerMacro abstractSlayerMacro) {
        if (abstractSlayerMacro.entity != null) {
            LivingEntity entity2 = abstractSlayerMacro.entity;
            Double amount = SlayerCleaveHelper.INSTANCE.getAmount();
            if (amount != null) {
                double value = amount;
                List list = SequencesKt.toList(SequencesKt.filter(MobHeadTextureUtil.resolveSequenceForBounds(entity2.getBoundingBox().inflate(value)), ((kotlin.jvm.functions.Function1) entity -> AbstractSlayerMacro.matchesEntity((Entity) entity))));
                Iterable iterable = list;
                for (Object item : iterable) {
                    Entity entity3 = (Entity) item;
                    new PlayerInteractionEvent.FallbackEntityAttack((LivingEntity) entity3).postEvent();
                }
            } else {
                new PlayerInteractionEvent.FallbackEntityAttack(entity2).postEvent();
            }
        }
    }

    static void processAbstractSlayerMacro(AbstractSlayerMacro abstractSlayerMacro, Vec3 vec2, boolean flag, Vec3 vec3, int idx, Object obj) {
        if (obj != null) {
            throw new UnsupportedOperationException("Super calls with default arguments not supported in this target, function: getAwayFromPosition");
        } else {
            if ((idx & 1) != 0) {
                vec2 = SlayerBossEntityTracker.INSTANCE.getPosition();
            }
            if ((idx & 2) != 0) {
                flag = true;
            }
            if ((idx & 4) != 0) {
                vec3 = null;
            }
            abstractSlayerMacro.moveAwayFromPosition(vec2, flag, vec3);
        }
    }
}
