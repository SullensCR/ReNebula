package zip.renebula.client.feature.fishing.tasks;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Unit;
import kotlin.collections.ArraysKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.random.Random;
import kotlin.ranges.RangesKt;
import kotlin.time.Clock.System;
import kotlin.time.Instant;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import zip.renebula.client.config.setting.MinMaxValue;
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.ChatEvents.ReceiveMessageEvent;
import zip.renebula.client.event.FailsafeEvents.PlayerDeathFailsafeEvent;
import zip.renebula.client.feature.combat.CombatWeaponHelper;
import zip.renebula.client.feature.combat.FireVeilController;
import zip.renebula.client.feature.failsafes.detector.FailedRodCastFailsafe;
import zip.renebula.client.feature.failsafes.detector.LavaReplacedFailsafe;
import zip.renebula.client.feature.fishing.AutoBaitTask;
import zip.renebula.client.feature.fishing.AutoLotusEaterTask;
import zip.renebula.client.feature.fishing.FishingHotspotPredictor;
import zip.renebula.client.feature.fishing.FishingMacroFeature;
import zip.renebula.client.feature.fishing.FishingMacroFeature.FishingGearSlot;
import zip.renebula.client.feature.fishing.FishingMacroFeature.FishingMode;
import zip.renebula.client.feature.fishing.FishingMacroFeature.MacroState;
import zip.renebula.client.feature.fishing.FishingPoolEscapeTask;
import zip.renebula.client.feature.fishing.FishingTargetScanner;
import zip.renebula.client.feature.fishing.FrogglesHotspotTracker;
import zip.renebula.client.feature.fishing.PredictedHotspotOverlay;
import zip.renebula.client.feature.fishing.SeaCreatureCombatManager;
import zip.renebula.client.feature.fishing.SouthReachesRecoveryTask;
import zip.renebula.client.feature.fishing.mechanics.FishingSpotFinder;
import zip.renebula.client.feature.fishing.mechanics.FishingWaterChunkScanner;
import zip.renebula.client.feature.fishing.mechanics.WaterSubmergeRecoveryTask;
import zip.renebula.client.feature.mining.HeatManagementTask;
import zip.renebula.client.network.packet.IrcAndChatPackets.DirectSendMessagePacket;
import zip.renebula.client.skyblock.item.SkyBlockItemUtils;
import zip.renebula.client.skyblock.menu.SkyBlockMenuHelper;
import zip.renebula.client.skyblock.party.SkyBlockPartyTracker;
import zip.renebula.client.skyblock.pet.PetSwapperTask;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.wardrobe.LoadoutSwapperTask;
import zip.renebula.client.skyblock.wardrobe.WardrobeSwapperTask;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.inventory.HotbarSlotStack;
import zip.renebula.client.util.io.DesktopNotificationService;
import zip.renebula.client.util.kotlin.KotlinStringUtils;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.pathfinding.etherwarp.EtherwarpExecutorTask;
import zip.renebula.client.util.player.InputController;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.player.MovementController;
import zip.renebula.client.util.rotation.core.RotationController;
import zip.renebula.client.util.text.NebulaChatLogger;
import zip.renebula.client.util.world.WorldUtils;

public final class FishingLifecycleHelper {

    private FishingLifecycleHelper() {}

    public static void resetTransientState(FishingMacroFeature self) {
        if (self.getMacroState() == MacroState.RETURNING_TO_SOUTH_REACHES_SPOT) {
            FishingMacroFeature.handleFishingMacroFeature(self, MacroState.POSITION_CENTER, null, 2, null);
        }
        stopSubTasksAndControllers(self);
        FishingMacroFeature.counter = 0;
        FishingMacroFeature.activeCounter = 0;
        FishingMacroFeature.primaryLastTriggeredAt = Instant.Companion.getDISTANT_PAST();
        FishingMacroFeature.secondaryLastTriggeredAt = Instant.Companion.getDISTANT_PAST();
        FishingMacroFeature.activeLastTriggeredAt = System.INSTANCE.now();
        FishingMacroFeature.lastTriggeredAt = Instant.Companion.getDISTANT_PAST();
        FishingMacroFeature.currentLastTriggeredAt = Instant.Companion.getDISTANT_PAST();
        FishingMacroFeature.currentCounter = 0;
        FishingMacroFeature.active = false;
        FishingMacroFeature.trackedSet.clear();
        FishingMacroFeature.primaryActive = false;
        FishingMacroFeature.secondaryActive = false;
        FishingMacroFeature.cachedActive = false;
        FishingMacroFeature.nextActive = false;
        FishingMacroFeature.primaryCounter = 0;
        FishingMacroFeature.cooldownTimer.reset();
    }

    private static void stopSubTasksAndControllers(FishingMacroFeature self) {
        FireVeilController.INSTANCE.stopTask();
        PathfindingEngine.INSTANCE.updatePathfindingEngineNow();
        EtherwarpExecutorTask.INSTANCE.stopIfRunning();
        HotbarSlotStack.INSTANCE.resetState();
        RotationController.INSTANCE.stopTask();
        self.stopIdleLookHandle();
        self.stopActiveRotationHandle();
        LavaReplacedFailsafe.INSTANCE.resetDetector();
        FailedRodCastFailsafe.INSTANCE.resetDetector();
        AutoRainTask.INSTANCE.stopTask();
        AutoBaitTask.INSTANCE.stopTask();
        AutoLotusEaterTask.INSTANCE.stopTask();
        HeatManagementTask.INSTANCE.stopTask();
        FishingPoolEscapeTask.INSTANCE.stopTask();
        WaterSubmergeRecoveryTask.INSTANCE.stopTask();
        FishingFlarePlacerTask.INSTANCE.stopTask();
        FishingTrashDropTask.INSTANCE.stopTask();
        PetSwapperTask.INSTANCE.stopTask();
        WardrobeSwapperTask.INSTANCE.stopIfRunning();
        LoadoutSwapperTask.INSTANCE.stopIfRunning();
        FishingMacroFeature.FishingRodCastGuard.INSTANCE.updateCastGuardNow();
        FishingMacroFeature.fishingGrappleshot.resetStatePrimary();
        FrogglesHotspotTracker.INSTANCE.updateFrogglesHotspot();
        FishingTargetScanner.INSTANCE.setActive(null);
    }

    public static boolean isBusy(FishingMacroFeature self, int[] loadoutSwaps) {
        if (MinecraftAccessor.getPlayer() == null || MinecraftAccessor.getLevel() == null) {
            return false;
        }
        if (Objects.equals(SkyBlockProfileTracker.INSTANCE.getDEFERRED_TEXT(), "South Reaches")) {
            self.setFishingType(FishingMode.STRIDERSURFER.ordinal());
        }
        if (!validateWardrobeSlots(self, loadoutSwaps)) {
            return false;
        }
        if (self.isFishingMode(FishingMode.BARN) && self.getBlockPos() == null) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "Set the fall down position close to the player for barn fishing!");
            return false;
        }
        if (self.isFishingMode(FishingMode.WORM) && !validateWormPartyRoles(self)) {
            return false;
        }
        if (self.getUseBlackHole() && !self.isFishingMode(FishingMode.NORMAL)) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "Black Hole can only be used with Normal Fishing! Disabling this feature...");
            self.setUseBlackHole(false);
            return false;
        }
        return true;
    }

    private static boolean validateWardrobeSlots(FishingMacroFeature self, int[] loadoutSwaps) {
        if (self.getWardrobeSlotFishing().intValue() == 0) {
            return true;
        }
        int[] slots = new int[]{
            self.getWardrobeSlotFishing().intValue(),
            self.getWardrobeSlotThunder().intValue(),
            self.getWardrobeSlotVanquisher().intValue(),
            self.getWardrobeSlotLordJawbus().intValue(),
            self.getWardrobeSlotTitanoboa().intValue(),
            self.getWardrobeSlotWikiTiki().intValue(),
            self.getWardrobeSlotReindrake().intValue(),
            self.getWardrobeSlotNessie().intValue(),
            self.getSetupSlotWormAttack().intValue()
        };
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] > 18 && !ArraysKt.contains(loadoutSwaps, i)) {
                NebulaChatLogger.processTextSecondary(
                    self.getMacroName(),
                    "Wardrobe slots must be between 1 and 18. Select entries under Use Loadout For to use slots 19-27."
                );
                return false;
            }
        }
        return true;
    }

    private static boolean validateWormPartyRoles(FishingMacroFeature self) {
        int lsm = self.getLootShareMode();
        if (lsm != 0 && SkyBlockPartyTracker.INSTANCE.getEntriesList() == 0) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "You must be in a party to use loot share mode for worm fishing!");
            return false;
        }
        if (lsm == 1 && !SkyBlockPartyTracker.INSTANCE.isEntry()) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "You must be the party leader to use Killer role for party worm fishing!");
            return false;
        }
        if (lsm == 2 && SkyBlockPartyTracker.INSTANCE.isEntry()) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "You cannot be the party leader to use Share role for party worm fishing!");
            return false;
        }
        return true;
    }

    public static boolean onEnable(FishingMacroFeature self) {
        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (!validatePlayerStateOnEnable(self, player) || !validateRequiredGearOnEnable(self)) {
            return false;
        }
        if (!FishingMacroFeature.AbiphoneHeatGuard.INSTANCE.shouldHeatGuard()) {
            return false;
        }
        FishingMacroFeature.FishingRodCastGuard.INSTANCE.updateCastGuardNow();
        FishingMacroFeature.conditionPredicate = SkyBlockProfileTracker.INSTANCE.getEntry();
        FishingMacroFeature.rotation = null;
        FishingMacroFeature.targetPosition = null;
        FishingMacroFeature.activeTargetPos = null;
        FishingWaterChunkScanner.INSTANCE.resetChunkScanner();
        SeaCreatureCombatManager.handleSeaCreatureCombatManager(SeaCreatureCombatManager.INSTANCE, false, 1, null);
        FishingFlarePlacerTask.INSTANCE.updateFlarePlacerSafe();
        FishingMacroFeature.activeTargetPosition = null;
        return initializeStartingTargetAndState(self, player);
    }

    private static boolean validatePlayerStateOnEnable(FishingMacroFeature self, LocalPlayer player) {
        if (player == null) {
            return false;
        }
        if (!SkyBlockProfileTracker.INSTANCE.isSecondaryActive()) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "You must be on Skyblock!");
            return false;
        }
        FishingTargetScanner.INSTANCE.setActive(null);
        if (!self.isFishingMode(FishingMode.TROPHY)
            && !self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE)
            && FishingTargetScanner.INSTANCE.isStateInternal()) {
            NebulaChatLogger.processTextPrimary(
                self.getMacroName(),
                "Trophy Armor can only be used with Trophy and Hotspot/Wormhole fishing modes! Changing to Trophy Fishing Type."
            );
            self.setFishingType(FishingMode.TROPHY.ordinal());
            return false;
        }
        if (self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE) && self.getHotspotChangerTarget() == 1) {
            String headId = SkyBlockItemUtils.resolveText(player.getItemBySlot(EquipmentSlot.HEAD));
            if (!Objects.equals(headId, "FROGGLES_DIAMOND") && !Objects.equals(headId, "FROGGLES_GOLD")) {
                NebulaChatLogger.processTextSecondary(self.getMacroName(), "Wormhole changer needs Diamond or Gold Froggles.");
                return false;
            }
        }
        if (!player.onGround() && !self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE)) {
            NebulaChatLogger.processTextSecondary(self.getMacroName(), "You must be on the ground!");
            return false;
        }
        if (self.isFishingMode(FishingMode.BARN)) {
            BlockPos fallPos = self.getBlockPos();
            if (fallPos == null || WorldUtils.horizontalDistance(player.position(), WorldUtils.centerOf(fallPos)) > 15.0) {
                NebulaChatLogger.processTextSecondary(self.getMacroName(), "Set the fall down position close to the player for barn fishing!");
                return false;
            }
        }
        return true;
    }

    private static boolean validateRequiredGearOnEnable(FishingMacroFeature self) {
        if (self.getUseBlackHole()
            && (!CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.BLACK_HOLE, false)
                || !CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.AXE, false))) {
            return false;
        }
        if (!CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.ROD, false)) {
            return false;
        }
        if (self.isFishingMode(FishingMode.BARN) && !CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.AOTVE, false)) {
            return false;
        }
        if (!self.isFishingMode(FishingMode.STRIDERSURFER)
            && SkyBlockProfileTracker.INSTANCE.getEntry() == SkyBlockProfileTracker.Stage.GALATEA
            && !CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.AXE, false)) {
            return false;
        }
        if (self.getForceFlayOnMobsHPAbove().doubleValue() > 0.0
            && !CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.FLAY, false)) {
            return false;
        }
        if (self.isFishingMode(FishingMode.STRIDERSURFER)) {
            if (!CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.FLAY, false)
                || !CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.AXE, false)) {
                return false;
            }
            if (self.getWeaponType() != 0 && self.getWeaponType() != 4) {
                self.setWeaponType(0);
            }
            return true;
        }
        FishingGearSlot reqSlot = resolveRequiredWeaponSlot(self.getWeaponType());
        return CombatWeaponHelper.INSTANCE.canHandleEntry(reqSlot, false);
    }

    private static FishingGearSlot resolveRequiredWeaponSlot(int weaponType) {
        if (weaponType == 1) {
            return FishingGearSlot.AOTVE;
        }
        if (weaponType == 4) {
            return FishingGearSlot.FLAY;
        }
        return FishingGearSlot.WEAPON;
    }

    private static boolean initializeStartingTargetAndState(FishingMacroFeature self, LocalPlayer player) {
        if (self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE)) {
            if (self.getPondSelection() != 0) {
                NebulaChatLogger.processTextPrimary(
                    self.getMacroName(),
                    "Warning! Hotspot changer requires automatic pond selection. This setting has been overridden."
                );
                self.setPondSelection(0);
            }
            if (self.getHotspotChangerTarget() == 0 && SkyBlockMenuHelper.INSTANCE.resolveCount(new String[]{"HOTSPOT_RADAR"}) == null) {
                NebulaChatLogger.processTextSecondary(self.getMacroName(), "You need a Hotspot Radar for hotspot changer. Disabling.");
                return false;
            }
            FishingMacroFeature.handleFishingMacroFeature(self, MacroState.FINDING_HOTSPOT, null, 2, null);
            return true;
        }
        if (!self.isFishingMode(FishingMode.STRIDERSURFER) && self.getPondSelection() == 0) {
            BlockPos pondPos = FishingSpotFinder.INSTANCE.getBlockPos();
            if (pondPos == null) {
                NebulaChatLogger.processTextSecondary(self.getMacroName(), "Unable to find any pond nearby!");
                return false;
            }
            FishingMacroFeature.activeTargetPos = pondPos;
        }
        FishingMacroFeature.targetPos = self.isFishingMode(FishingMode.STRIDERSURFER)
            ? SouthReachesRecoveryTask.INSTANCE.getANCHOR_POS()
            : MobHeadTextureUtil.resolveBlockPosForEntity(player);
        if (self.isFishingMode(FishingMode.BARN) && self.getTravelConfig().isState()) {
            NebulaChatLogger.processTextPrimary(
                self.getMacroName(),
                "Warning! You have Etherwarp in Travel Modes, make sure you are standing at the edge so it can actually etherwarp back from fall down position."
            );
        }
        if (self.isFishingMode(FishingMode.STRIDERSURFER)) {
            self.setPondSelection(0);
            FishingMacroFeature.handleFishingMacroFeature(self, MacroState.POSITION_CENTER, null, 2, null);
            SouthReachesRecoveryTask.INSTANCE.handleResult(Unit.INSTANCE, Unit.INSTANCE);
        } else {
            FishingMacroFeature.handleFishingMacroFeature(self, MacroState.STARTING, null, 2, null);
        }
        return true;
    }

    public static void onReturned(FishingMacroFeature self) {
        SouthReachesRecoveryTask.INSTANCE.handleResult(Unit.INSTANCE, Unit.INSTANCE);
        if (SouthReachesRecoveryTask.INSTANCE.isRunning()) {
            return;
        }
        if (self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE)) {
            FishingMacroFeature.activeTargetPos = null;
            FishingMacroFeature.targetPos = null;
            FrogglesHotspotTracker.INSTANCE.updateFrogglesHotspot();
            self.executeFishingMacroNativeAlt(MacroState.FINDING_HOTSPOT, 500L);
        } else if (self.getMacroState() != MacroState.ATTACKING) {
            self.executeFishingMacroNativeAlt(MacroState.POSITION_CENTER, 500L);
        } else {
            SeaCreatureCombatManager.handleSeaCreatureCombatManager(SeaCreatureCombatManager.INSTANCE, false, false, 3, null);
        }
    }

    public static void onPlayerDeathFailsafeEvent(FishingMacroFeature self, PlayerDeathFailsafeEvent event) {
        event.cancel();
        if (self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE)) {
            FishingMacroFeature.activeTargetPos = null;
            FishingMacroFeature.targetPos = null;
            FrogglesHotspotTracker.INSTANCE.updateFrogglesHotspot();
            self.executeFishingMacroNativeAlt(MacroState.FINDING_HOTSPOT, 500L);
            return;
        }
        if (!SeaCreatureCombatManager.INSTANCE.shouldCreatureCombatNow()
            && FishingMacroFeature.canFishingMacroFeature(self, null, false, 3, null)) {
            return;
        }
        self.resetTransientState();
        self.setText("Going back to the fishing spot...");
        MacroState nextState = SeaCreatureCombatManager.INSTANCE.shouldCreatureCombatNow()
            ? MacroState.ATTACKING
            : MacroState.POSITION_CENTER;
        self.setMacroStateValue(nextState);
        if (self.canReturnBack()) {
            MacroBase.returnBackAndContinueWithDefaults(self, null, null, null, 7, null);
        }
    }

    public static void onReceiveMessageEvent(FishingMacroFeature self, ReceiveMessageEvent event) {
        DirectSendMessagePacket msg = event.getMessage();
        if (!Objects.equals(msg.getName(), "FishingMacro")) {
            return;
        }
        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (!Objects.equals(msg.getTo(), player != null ? player.getUUID() : null) || AutoBaitTask.INSTANCE.isRunning()) {
            return;
        }
        String senderName = resolveSenderName(msg);
        if (senderName == null) {
            return;
        }
        String content = msg.getMessage();
        if (Objects.equals(content, "ATTACKED_LOOT_SHARE") && self.getLootShareMode() == 1) {
            FishingMacroFeature.trackedSet.add(senderName);
            self.setText(senderName + " has attacked the loot share!");
            if (SeaCreatureCombatManager.INSTANCE.shouldCreatureCombatDirect() && self.getMacroState() != MacroState.ATTACKING) {
                self.executeFishingMacroNativeAlt(MacroState.ATTACKING, 500L);
            }
        } else if (Objects.equals(content, "FORCE_ATTACK")) {
            self.setText(senderName + " requested to attack in loot share mode.");
            FishingMacroFeature.active = true;
            if (self.getLootShareMode() == 2 && self.getMacroState() != MacroState.ATTACKING) {
                FishingMacroFeature.handleFishingMacroFeature(self, MacroState.ATTACKING, null, 2, null);
            }
        }
    }

    private static String resolveSenderName(DirectSendMessagePacket msg) {
        ClientPacketListener conn = MinecraftAccessor.getInstance().getConnection();
        if (conn == null) {
            return null;
        }
        Collection<PlayerInfo> online = conn.getOnlinePlayers();
        if (online == null) {
            return null;
        }
        for (PlayerInfo info : online) {
            if (Objects.equals(info.getProfile().id(), msg.getFrom())) {
                return info.getProfile().name();
            }
        }
        return null;
    }

    public static void transitionMacroState(
        FishingMacroFeature self,
        MacroState newState,
        Long delayMs,
        Function1<LivingEntity, CharSequence> targetFormatter
    ) {
        MacroState prevState = self.getMacroState();
        self.setText("State: " + prevState + " -> " + newState);
        if (newState == MacroState.FINDING_HOTSPOT && prevState != newState) {
            PredictedHotspotOverlay.INSTANCE.updatePredictedHotspot();
        }
        if (prevState != newState && (prevState == MacroState.ATTACKING || newState == MacroState.ATTACKING)) {
            List<LivingEntity> items = SeaCreatureCombatManager.INSTANCE.getItems();
            String joined = KotlinStringUtils.joinToString(items, ", ", targetFormatter);
            self.setText("Targets (" + items.size() + "): " + joined);
        }
        if (prevState == MacroState.AWAITING && newState != MacroState.AWAITING) {
            FishingMacroFeature.FishingRodCastGuard.INSTANCE.updateCastGuardNow();
            self.stopIdleLookHandle();
            self.stopActiveRotationHandle();
        }
        if (prevState != newState) {
            if (prevState == MacroState.RETURNING_TO_SOUTH_REACHES_SPOT) {
                SouthReachesRecoveryTask.INSTANCE.stopTask();
            }
            PathfindingEngine.INSTANCE.updatePathfindingEngineNow();
            EtherwarpExecutorTask.INSTANCE.stopIfRunning();
            HotbarSlotStack.INSTANCE.resetState();
            FishingMacroFeature.fishingGrappleshot.resetStatePrimary();
        }
        self.setMacroStateValue(newState);
        if (delayMs != null) {
            self.setFishingMacroAlt(delayMs);
        }
        if (newState != MacroState.POSITION_CENTER
            && newState != MacroState.STARTING
            && newState != MacroState.AWAITING
            && newState != MacroState.WAITING_FOR_ENTITY) {
            FishingMacroFeature.activeCounter = 0;
        }
        if (RotationController.INSTANCE.isRunning()) {
            RotationController.INSTANCE.stopTask();
        }
        if (newState == MacroState.ATTACKING && !self.isFishingMode(FishingMode.WORM)) {
            FishingMacroFeature.counter = 0;
        }
    }

    public static void tickFindingHotspot(FishingMacroFeature self) {
        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (player == null) {
            return;
        }
        if (player.fishing != null && CombatWeaponHelper.INSTANCE.isWeaponReady()) {
            self.triggerRightClickIfReady();
            return;
        }
        int maxAttempts = self.getHotspotChangerTarget() == 1 ? 10 : 5;
        if (FishingMacroFeature.currentCounter >= maxAttempts) {
            NebulaChatLogger.processTextSecondary(
                self.getMacroName(), "Failed to find or reach a new " + self.getWormhole() + " after " + maxAttempts + " attempts."
            );
            DesktopNotificationService.INSTANCE.processText(
                self.getMacroName(), "Failed to find " + self.getWormhole() + " after " + maxAttempts + " attempts."
            );
            MacroLifecycleManager.INSTANCE.scheduleMacroTransition(self, MacroLifecycleManager.Mode.ERROR);
            return;
        }
        PredictedHotspotOverlay.RadarSignalPacket signal = PredictedHotspotOverlay.INSTANCE.getRadarSignalPacket();
        if (signal != null) {
            handleHotspotPredictionResult(self, signal);
            return;
        }
        if (self.getHotspotChangerTarget() == 1) {
            FishingMacroFeature.currentCounter++;
            self.setFishingMacroAlt(1337L);
            return;
        }
        if (!CombatWeaponHelper.INSTANCE.matchesText("HOTSPOT_RADAR")) {
            CombatWeaponHelper.INSTANCE.canHandleEntry(FishingGearSlot.RADAR, true);
            self.setFishingMacroAlt(250L);
        } else {
            self.triggerRightClickIfReady();
            FishingMacroFeature.currentCounter++;
            self.setFishingMacroAlt(1337L);
        }
    }

    public static void handleHotspotPredictionResult(FishingMacroFeature self, PredictedHotspotOverlay.RadarSignalPacket signal) {
        FishingHotspotPredictor.PredictionResult res = FishingHotspotPredictor.INSTANCE.computePredictionResultNative(signal);
        if (Intrinsics.areEqual(res, FishingHotspotPredictor.PredictionResult.Pending.INSTANCE)) {
            return;
        }
        if (Intrinsics.areEqual(res, FishingHotspotPredictor.PredictionResult.Unavailable.INSTANCE)) {
            self.setFishingMacroAlt(1000L);
        } else if (Intrinsics.areEqual(res, FishingHotspotPredictor.PredictionResult.RateLimited.INSTANCE)) {
            self.setFishingMacroAlt(30000L);
        } else if (Intrinsics.areEqual(res, FishingHotspotPredictor.PredictionResult.NotFound.INSTANCE)) {
            NebulaChatLogger.logText(self.getMacroName(), "Unable to find " + self.getWormhole() + " near " + signal.getTargetPosition());
            PredictedHotspotOverlay.INSTANCE.updatePredictedHotspot();
            if (signal.getByteVal() != 2) {
                FishingMacroFeature.currentCounter++;
                self.setFishingMacroAlt(60000L);
            } else {
                self.setFishingMacroAlt(1337L);
            }
        } else if (res instanceof FishingHotspotPredictor.PredictionResult.Found found) {
            applyFoundHotspot(self, found, signal);
        } else {
            throw new NoWhenBranchMatchedException();
        }
    }

    public static void applyFoundHotspot(
        FishingMacroFeature self,
        FishingHotspotPredictor.PredictionResult.Found found,
        PredictedHotspotOverlay.RadarSignalPacket signal
    ) {
        BlockPos pos = found.getTargetPos();
        if (pos == null) {
            FishingMacroFeature.currentCounter++;
            self.setFishingMacroAlt(1337L);
            return;
        }
        PredictedHotspotOverlay.INSTANCE.handlePosition(
            found.getTargetPosition(), found.getThreshold(), signal.getByteVal() == 1
        );
        FishingMacroFeature.targetPos = pos;
        FishingMacroFeature.activeTargetPos = found.isActive() ? pos : WorldUtils.toBlockPos(found.getTargetPosition());
        self.adjustActiveTargetBelowAir();
        NebulaChatLogger.logText(
            self.getMacroName(),
            "Found new hotspot: " + found.isActive() + " | source " + Byte.valueOf(signal.getByteVal())
                + " | asked " + signal.getTargetPosition() + " | match " + found.getTargetPosition()
                + " | " + FishingMacroFeature.targetPos + " | " + FishingMacroFeature.activeTargetPos
        );
        LocalPlayer player = MinecraftAccessor.getPlayer();
        long delay = player != null && player.position().distanceTo(WorldUtils.centerOf(pos)) > 20.0 ? 1000L : 0L;
        self.executeFishingMacroNativeAlt(MacroState.POSITION_CENTER, delay);
    }

    public static void onHotspotMismatch(FishingMacroFeature self) {
        FishingMacroFeature.currentCounter++;
        if (self.getHotspotChangerTarget() == 1) {
            FishingMacroFeature.canFishingMacroFeature(self, null, false, 3, null);
            NebulaChatLogger.logText(self.getMacroName(), "Approaching the wormhole again");
            return;
        }
        NebulaChatLogger.processText(
            self.getMacroName(), "Predicted hotspot doesn't seem to match the actual hotspot, finding a new one..."
        );
        PredictedHotspotOverlay.INSTANCE.updatePredictedHotspot();
        FishingMacroFeature.handleFishingMacroFeature(self, MacroState.FINDING_HOTSPOT, null, 2, null);
    }

    public static boolean scheduleNextHotspotSearch(FishingMacroFeature self, Vec3 vec, boolean resetFroggles) {
        if (!MacroLifecycleManager.INSTANCE.hasState()
            || !Objects.equals(MacroLifecycleManager.INSTANCE.getActiveMacro(), self)
            || self.isPaused()
            || AutoLotusEaterTask.INSTANCE.isRunning()
            || AutoBaitTask.INSTANCE.isRunning()
            || !self.isFishingMode(FishingMode.HOTSPOT_WORMHOLE)) {
            return false;
        }
        BlockPos activePos = FishingMacroFeature.activeTargetPos;
        if (vec != null && activePos != null && WorldUtils.horizontalDistance(vec, WorldUtils.centerOf(activePos)) > 8.0) {
            return false;
        }
        FishingMacroFeature.activeTargetPos = null;
        FishingMacroFeature.targetPos = null;
        PredictedHotspotOverlay.INSTANCE.updatePredictedHotspot();
        if (resetFroggles) {
            FrogglesHotspotTracker.INSTANCE.updateFrogglesHotspot();
        }
        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (player != null && player.fishing != null && !FishingTargetScanner.INSTANCE.isStateFallback()) {
            self.triggerRightClickIfReady();
        }
        InputController.INSTANCE.releaseAllInputs();
        MovementController.OverrideClientInput.INSTANCE.clearAllOverrides();
        PathfindingEngine.INSTANCE.updatePathfindingEngineNow();
        MinMaxValue delayRange = self.getHotspotChangeDelay();
        double minSec = delayRange.getMin();
        double maxSec = delayRange.getMax();
        double chosenSec = minSec + Random.Default.nextDouble() * RangesKt.coerceAtLeast(maxSec - minSec, 0.0);
        long delayMs = RangesKt.coerceAtLeast((long) (chosenSec * 1000.0), 500L);
        self.setText("Finding a new hotspot in " + delayMs + "ms...");
        self.executeFishingMacroNativeAlt(MacroState.FINDING_HOTSPOT, delayMs);
        return true;
    }
}
