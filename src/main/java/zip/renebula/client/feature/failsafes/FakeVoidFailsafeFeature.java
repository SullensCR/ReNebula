package zip.renebula.client.feature.failsafes;

import androidx.compose.runtime.internal.StabilityInferred;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import kotlin.Unit;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.reflect.KClass;
import kotlin.time.Clock.System;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.LocalPlayer;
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
import zip.renebula.client.core.NebulaRuntime;
import zip.renebula.client.event.WorldEvents.WorldChangeEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.failsafes.detector.FailsafeDetector;
import zip.renebula.client.feature.failsafes.detector.FailsafeWarpDetector;
import zip.renebula.client.feature.mining.DwarvenCommissionsMacroFeature;
import zip.renebula.client.feature.mining.MiningMacroFeature;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.FailsafesModule;
import zip.renebula.client.skyblock.scoreboard.SkyBlockProfileTracker;
import zip.renebula.client.skyblock.tab.TabListStateTracker;
import zip.renebula.client.ui.compose.facade.KotlinStdlib;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.player.MinecraftAccessor;

public final class FakeVoidFailsafeFeature implements FailsafeDetector, FeatureBase {
    public static final FakeVoidFailsafeFeature INSTANCE = new FakeVoidFailsafeFeature();
    public static List items;
    public static boolean active;
    public static final String FAKE_VOID_LABEL = "Fake Void";
    public static final SettingCategory failsafeSetting = ConfigManager.getOrCreateCategoryWithDefaults(
        FailsafesModule.INSTANCE.getConfigManager(), INSTANCE.getFailsafeName() + " Failsafe", null, 2, null
    );
    public static final boolean enabled = true;
    public static final Set entries;
    public static final CooldownTimer TIMEOUT_DURATION = new CooldownTimer(DurationKt.toDuration(3, DurationUnit.SECONDS));
    public static final CooldownTimer ALT_TIMEOUT_DURATION = new CooldownTimer(DurationKt.toDuration(10, DurationUnit.SECONDS));

    private boolean shouldItems() {
        List secondaryItems = TabListStateTracker.INSTANCE.getSecondaryItems();
        if (items != secondaryItems) {
            items = secondaryItems;
            Iterable iterable = secondaryItems;
            boolean flag;
            if (iterable instanceof Collection && ((Collection)iterable).isEmpty()) {
                flag = false;
            } else {
                Iterator it = iterable.iterator();

                flag = false;
                while (it.hasNext()) {

                    Object obj = it.next();
                    String str = (String)obj;
                    CharSequence text = str;
                    String[] strs = new String[]{"Cold: -99", "Cold: -100"};
                    if (NebulaRuntime.valueWithDefaults(text, strs, false, 2, null)) {
                        flag = true;
                        break;
                    }
                }
            }

            active = flag;
        }

        return active;
    }

    @Override
    public String getFailsafeName() {
        return FAKE_VOID_LABEL;
    }

    @Override
    public SettingCategory getSettingCategory() {
        return failsafeSetting;
    }

    @Override
    public boolean getEnabled() {
        return enabled;
    }

    @Override
    public void resetDetector() {
    }

    @Subscribe
    public final void onWorldChangeEvent(WorldChangeEvent worldChangeEvent) {
        ALT_TIMEOUT_DURATION.reset();
    }

    @Override
    public void triggerFailsafe(Object obj) {
        FailsafeGeneralFeature.applyWithDefaults(FailsafeGeneralFeature.INSTANCE, this, 70, null, 4, null);
    }

    public final boolean isFakeVoidPosition(Vec3 vec) {
        MacroBase activeMacro = MacroLifecycleManager.INSTANCE.getActiveMacro();
        if (activeMacro == null) {
            return false;
        }

        LocalPlayer player = MinecraftAccessor.getPlayer();
        if (player == null) {
            return false;
        }

        if (player.getMaxHealth() <= 500.0F) {
            return false;
        }

        if ((double) (player.getHealth() / player.getMaxHealth()) < 0.8) {
            TIMEOUT_DURATION.reset();
            return false;
        }

        if (FailsafeWarpDetector.INSTANCE.isCooldownTimer()) {
            return false;
        }

        if (!CooldownTimer.hasElapsedWithDefaults(TIMEOUT_DURATION, false, 1, null)
            || !CooldownTimer.hasElapsedWithDefaults(ALT_TIMEOUT_DURATION, false, 1, null)) {
            return false;
        }

        if (activeMacro.isPausedOrTravelling()
            || !entries.contains(activeMacro)
            || SkyBlockProfileTracker.INSTANCE.getEntry() != SkyBlockProfileTracker.Stage.DWARVEN_MINES) {
            return false;
        }

        if (vec.distanceTo(new Vec3(-48.5, 200.0, -121.5)) < 5.0 && !this.shouldItems()) {
            this.triggerFailsafe(null);
            return true;
        }

        return false;
    }



















    static {
        Object[] objs = new Object[]{DwarvenCommissionsMacroFeature.INSTANCE, MiningMacroFeature.INSTANCE};
        entries = SetsKt.setOf(objs);
    }

}
