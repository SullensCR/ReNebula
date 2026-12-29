package zip.renebula.client.feature.failsafes;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Map;
import java.util.Set;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.MapsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.random.Random;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.Clock.System;
import kotlin.time.Duration;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import kotlin.time.Instant;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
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
import zip.renebula.client.core.ServerTickTracker;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.combat.CombatMacroFeature;
import zip.renebula.client.feature.failsafes.detector.FailsafeDetector;
import zip.renebula.client.feature.failsafes.detector.FailsafeWarpDetector;
import zip.renebula.client.feature.failsafes.detector.VelocityFailsafeFeature;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.FailsafesModule;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.util.pathfinding.engine.PathfindingEngine;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.rotation.core.RotationController;

public final class RotationFailsafeFeature implements FailsafeDetector, FeatureBase {
    public static final RotationFailsafeFeature INSTANCE = new RotationFailsafeFeature();
    public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(RotationFailsafeFeature.class, "enabled", "getEnabled()Z", 0)};
    public static final String FAILSAFE_NAME = "Rotation";
    public static final SettingCategory SETTING_CATEGORY = ConfigManager.getOrCreateCategoryWithDefaults(
        FailsafesModule.INSTANCE.getConfigManager(), INSTANCE.getFailsafeName() + " Failsafe", null, 2, null
    );
    public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, true, "Enabled", null, null, null, 28, null);
    public static final FailsafeTriggerDelay DETECTION_TRACKER = new FailsafeTriggerDelay(((kotlin.jvm.functions.Function0) RotationFailsafeFeature::cancelActiveRotations));
    public static Pair pendingRotationCheck;
    public static Rotation lastExpectedRotation;

    @Override
    public String getFailsafeName() {
        return FAILSAFE_NAME;
    }




    @Override
    public void triggerFailsafe(Object obj) {
    }



    @Override
    public void resetDetector() {
        DETECTION_TRACKER.cancel();
    }

    @Override
    public boolean getEnabled() {
        return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
    }

    public final void evaluateRotationPacket(Rotation rotation, String packetType, Set flags) {
        MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (activeMacro == null || activeMacro.isPausedOrTravelling() || !INSTANCE.getEnabled() || player == null) {
            return;
        }
        Rotation previousRotation = new Rotation(Mth.wrapDegrees(player.yRotO), RangesKt.coerceIn(player.xRotO, -90.0F, 90.0F));
        float distance = previousRotation.computeDistance(rotation);
        Instant now = System.INSTANCE.now();
        if (isWhitelistedRotation(activeMacro, now, rotation, distance)) {
            return;
        }
        Rotation currentRotation = Rotation.COMPANION.getRotationSecondary();
        float currentDistance = Math.min(distance, currentRotation.computeDistance(rotation));
        if (currentDistance < 7.0F || FailsafeTeleportDetector.invokeWithDefaults(FailsafeTeleportDetector.INSTANCE, rotation, 0.0F, 2, null)) {
            return;
        }
        scheduleRotationFailsafeAlert(now, rotation, currentRotation, currentDistance, packetType, flags);
    }

    private static boolean isWhitelistedRotation(MacroBase activeMacro, Instant now, Rotation rotation, float distance) {
        if (ServerTickTracker.INSTANCE.getAverageTps() < 5.0F) {
            return true;
        }
        return activeMacro instanceof CombatMacroFeature
            && distance < 25.0F
            && KotlinStdlib.durationCompare(
                    KotlinStdlib.instantMinus(now, VelocityFailsafeFeature.INSTANCE.getLastExplosionTime()),
                    DurationKt.toDuration(500, DurationUnit.MILLISECONDS)) < 0;
    }

    private static void scheduleRotationFailsafeAlert(
            Instant now,
            Rotation rotation,
            Rotation currentRotation,
            float currentDistance,
            String packetType,
            Set flags) {
        lastExpectedRotation = rotation;
        pendingRotationCheck = TuplesKt.to(now, rotation);
        if (!FailsafeWarpDetector.INSTANCE.isCooldownTimer()) {
            if (!FailsafeTeleportDetector.INSTANCE.checkSecondaryConcurrent(rotation, currentDistance)
                && currentDistance > 20.0F) {
                double scale = (double) RangesKt.coerceAtMost(currentDistance, 180.0F) / 180.0;
                double pauseMs = (double) RangesKt.random(new IntRange(400, 700), Random.Default) * scale;
                RotationController.INSTANCE.applyTimestamp(DurationKt.toDuration(pauseMs, DurationUnit.MILLISECONDS));
            }
            if (PathfindingEngine.INSTANCE.hasPathfindingEngine()) {
                PathfindingEngine.INSTANCE.setPathfindingEngine(
                    DurationKt.toDuration(RangesKt.random(new IntRange(600, 900), Random.Default), DurationUnit.MILLISECONDS)
                );
            }
        }
        boolean isMinor = currentDistance <= 60.0F;
        int heat = isMinor ? 10 : 20;
        Pair[] pairs = new Pair[]{
            TuplesKt.to("distance", Double.valueOf(currentDistance)),
            TuplesKt.to("initialRotation", currentRotation),
            TuplesKt.to("packetRotation", rotation.toString()),
            TuplesKt.to("packetType", packetType),
            TuplesKt.to("flags", flags.toString())
        };
        Map payload = MapsKt.mapOf(pairs);
        FailsafeTriggerDelay.scheduleDefault(
            DETECTION_TRACKER,
            heat,
            0L,
            () -> RotationFailsafeFeature.triggerRotationFailsafe(isMinor, heat, payload),
            2,
            null
        );
    }


    @Override
    public SettingCategory getSettingCategory() {
        return SETTING_CATEGORY;
    }












public static final Unit cancelActiveRotations() {
        RotationController.INSTANCE.processTargetExtended();
        PathfindingEngine.INSTANCE.setPathfindingEngine(KotlinStdlib.durationZero());
        return Unit.INSTANCE;
    }

    // $VF: Could not create synchronized statement, marking monitor enters and exits
    // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
    public final void markExpectedRotation(Rotation rotation) {
        synchronized (MacroLifecycleManager.INSTANCE){} // $VF: monitorenter 

        try {
            boolean flag;
            if (lastExpectedRotation != null) {
                Rotation rotation2 = lastExpectedRotation;
                flag = (double)rotation2.computeDistance(rotation) < 7.0;
            } else {
                flag = false;
            }

            if (flag) {
                DETECTION_TRACKER.cancelIfWithinGraceWindow();
            }

        } finally {
            // $VF: monitorexit
        }
    }

    private static final Unit triggerRotationFailsafe(boolean flag, int idx, Map map) {
        if (PathfindingEngine.INSTANCE.hasPathfindingEngine()) {
            PathfindingEngine.INSTANCE
                .setPathfindingEngineNow(
                    DurationKt.toDuration(RangesKt.random(flag ? new IntRange(500, 1000) : new IntRange(1000, 2000), Random.Default), DurationUnit.MILLISECONDS)
                );
        }

        FailsafeGeneralFeature.INSTANCE.triggerFailsafeAction(INSTANCE, idx, map);
        return Unit.INSTANCE;
    }

}
