package zip.renebula.client.feature.failsafes;

import androidx.compose.runtime.internal.StabilityInferred;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Set;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.collections.MapsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.entity.Relative;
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
import zip.renebula.client.core.MacroBase;
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.failsafes.detector.FailsafeDetector;
import zip.renebula.client.feature.failsafes.reaction.FailsafeAlertsFeature;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.FailsafesModule;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.rotation.core.Rotation;
import zip.renebula.client.util.text.NebulaChatLogger;

public final class UpcomingStaffCheckFailsafeFeature implements FailsafeDetector, FeatureBase {
    public static final UpcomingStaffCheckFailsafeFeature INSTANCE = new UpcomingStaffCheckFailsafeFeature();
    public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(UpcomingStaffCheckFailsafeFeature.class, "enabled", "getEnabled()Z", 0)};
    public static final String UPCOMING_STAFF_CHECK_LABEL = "Upcoming Staff Check";
    public static final SettingCategory failsafeSetting = ConfigManager.getOrCreateCategoryWithDefaults(
        FailsafesModule.INSTANCE.getConfigManager(), INSTANCE.getFailsafeName() + " Failsafe", null, 2, null
    );
    public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, true, "Enabled", null, null, null, 28, null);
    public static final CooldownTimer TIMEOUT_DURATION = new CooldownTimer(DurationKt.toDuration(10, DurationUnit.SECONDS));

    @Override
    public String getFailsafeName() {
        return UPCOMING_STAFF_CHECK_LABEL;
    }

    @Override
    public SettingCategory getSettingCategory() {
        return failsafeSetting;
    }

    @Override
    public boolean getEnabled() {
        return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
    }

    @Override
    public void resetDetector() {
    }

    @Override
    public void triggerFailsafe(Object obj) {
    }

    public final boolean isStaffCheckTeleportPacket(ClientboundPlayerPositionPacket clientboundPlayerPositionPacket) {
        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (player == null) {
            return false;
        }

        Set<Relative> relatives = clientboundPlayerPositionPacket.relatives();
        double x = relatives.contains(Relative.X)
            ? player.getX() + clientboundPlayerPositionPacket.change().position().x
            : clientboundPlayerPositionPacket.change().position().x;
        double y = relatives.contains(Relative.Y)
            ? player.getY() + clientboundPlayerPositionPacket.change().position().y
            : clientboundPlayerPositionPacket.change().position().y;
        double z = relatives.contains(Relative.Z)
            ? player.getZ() + clientboundPlayerPositionPacket.change().position().z
            : clientboundPlayerPositionPacket.change().position().z;
        Vec3 targetPos = new Vec3(x, y, z);

        float yaw = relatives.contains(Relative.Y_ROT)
            ? player.getYRot() + clientboundPlayerPositionPacket.change().yRot()
            : clientboundPlayerPositionPacket.change().yRot();
        float pitch = relatives.contains(Relative.X_ROT)
            ? player.getXRot() + clientboundPlayerPositionPacket.change().xRot()
            : clientboundPlayerPositionPacket.change().xRot();
        Rotation targetRot = new Rotation(yaw, pitch);

        double targetDistSqr = targetPos.distanceToSqr(Vec3.ZERO);
        boolean matchesRotation = relatives.containsAll(CollectionsKt.listOf(new Relative[]{Relative.X_ROT, Relative.Y_ROT}))
            ? new Rotation(clientboundPlayerPositionPacket.change().yRot(), clientboundPlayerPositionPacket.change().xRot())
                .computeDistance(new Rotation(0.0F, 0.0F)) < 7.0F
            : targetRot.computeDistance(Rotation.COMPANION.getRotationSecondary()) < 1.0F;
        if (targetDistSqr < 0.25 && matchesRotation) {
            MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
            if (activeMacro != null
                && this.getEnabled()
                && !activeMacro.isPausedOrTravelling()
                && TIMEOUT_DURATION.hasElapsed(true)) {
                NebulaChatLogger.processTextSecondary(
                    "&cPossible staff check incoming. &6&oDO NOT REACT YET UNLESS JUSTIFIED! &cWatch your screen and don't overreact later!"
                );
                FailsafeAlertsFeature.INSTANCE.setText("Possible staff check incoming. DO NOT REACT YET UNLESS JUSTIFIED!");
            }
            return true;
        }

        return false;
    }



















}
