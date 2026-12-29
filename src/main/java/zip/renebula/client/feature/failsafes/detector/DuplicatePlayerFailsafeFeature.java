package zip.renebula.client.feature.failsafes.detector;

import com.mojang.blaze3d.platform.InputConstants.Key;
import java.awt.Color;
import java.util.List;
import java.util.Objects;
import kotlin.TuplesKt;
import kotlin.Unit;
import kotlin.collections.MapsKt;
import kotlin.jvm.functions.Function0;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.PropertyReference1Impl;
import kotlin.reflect.KClass;
import kotlin.reflect.KProperty;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import kotlin.time.DurationKt;
import kotlin.time.DurationUnit;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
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
import zip.renebula.client.core.MacroLifecycleManager;
import zip.renebula.client.event.ClientLifecycleEvents.ClientTickEvent;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.mining.commissions.ForgeSetup;
import zip.renebula.client.feature.visuals.camera.FreeCamFeature;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.misc.FailsafesModule;
import zip.renebula.client.util.entity.MobHeadTextureUtil;
import zip.renebula.client.util.math.CooldownTimer;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.feature.failsafes.FailsafeGeneralFeature;
public final class DuplicatePlayerFailsafeFeature implements FailsafeDetector, FeatureBase {
   public static final DuplicatePlayerFailsafeFeature INSTANCE = new DuplicatePlayerFailsafeFeature();
   public static final KProperty[] DELEGATED_PROPERTIES = new KProperty[]{new PropertyReference1Impl(DuplicatePlayerFailsafeFeature.class, "enabled", "getEnabled()Z", 0)};
   public static final String DUPLICATE_PLAYER_LABEL = "Duplicate Player";
   public static final SettingCategory failsafeSetting = ConfigManager.getOrCreateCategoryWithDefaults(
      FailsafesModule.INSTANCE.getConfigManager(), INSTANCE.getFailsafeName() + " Failsafe", null, 2, null
   );
   public static final ToggleSetting enabledSetting = FeatureBase.booleanSettingWithDefaults(INSTANCE, true, "Enabled", null, null, null, 28, null);
   public static final CooldownTimer TIMEOUT_DURATION = new CooldownTimer(DurationKt.toDuration(10, DurationUnit.SECONDS));

   @Subscribe
   public final void onStart(ClientTickEvent.Start start) {
      if (MacroLifecycleManager.INSTANCE.getActiveMacro() != null
         && !MacroLifecycleManager.INSTANCE.getActiveMacro().isPausedOrTravelling()
         && CooldownTimer.hasElapsedWithDefaults(TIMEOUT_DURATION, false, 1, null)
         && !FreeCamFeature.INSTANCE.isENABLED()) {
         Vec3 vec = MinecraftAccessor.getPlayer().position();
         double value = 3.0;
         AABB bounds = new AABB(
            vec.x - value - (double)1,
            vec.y - value - (double)1,
            vec.z - value - (double)1,
            vec.x + value + (double)1,
            vec.y + value + (double)1,
            vec.z + value + (double)1
         );
         Sequence sequence = MobHeadTextureUtil.resolveSequenceForBounds(bounds);
         List list = SequencesKt.toList(
            SequencesKt.filter(
               SequencesKt.filter(SequencesKt.filter(sequence, DuplicatePlayerFailsafeFeature.ActionCallback.INSTANCE), new DuplicatePlayerFailsafeFeature.SecondaryActionCallback(vec, value)),
               ((kotlin.jvm.functions.Function1) remotePlayer -> DuplicatePlayerFailsafeFeature.canHandleRemotePlayer((RemotePlayer) remotePlayer))
            )
         );
         if (!list.isEmpty()) {
            TIMEOUT_DURATION.reset();
            this.triggerFailsafe(MapsKt.mapOf(TuplesKt.to("samePlayersCount", list.size())));
         }
      }
   }

   @Override
   public String getFailsafeName() {
      return DUPLICATE_PLAYER_LABEL;
   }




   @Override
   public void triggerFailsafe(Object obj) {
      FailsafeGeneralFeature.INSTANCE.triggerFailsafeAction(this, 100, obj);
   }



   @Override
   public void resetDetector() {
      TIMEOUT_DURATION.rewindByDuration(DurationKt.toDuration(0, DurationUnit.SECONDS));
   }

   public static final boolean canHandleRemotePlayer(RemotePlayer remotePlayer) {
      return Objects.equals(remotePlayer.getUUID(), MinecraftAccessor.getInstance().getUser().getProfileId())
         && Objects.equals(remotePlayer.getGameProfile().name(), MinecraftAccessor.getInstance().getUser().getName())
         && remotePlayer.tickCount < 1200;
   }

   @Override
   public boolean getEnabled() {
      return (Boolean)enabledSetting.getValueDelegate(this, DELEGATED_PROPERTIES[0]);
   }


   @Override
   public SettingCategory getSettingCategory() {
      return failsafeSetting;
   }












   public static final class ActionCallback implements Function1 {
      public static final DuplicatePlayerFailsafeFeature.ActionCallback INSTANCE = new DuplicatePlayerFailsafeFeature.ActionCallback();

      public final Boolean resolveFlag(Object obj) {
         return obj instanceof RemotePlayer;
      }

      @Override
      public Object invoke(Object obj) {
         return this.resolveFlag(obj);
      }
   }

   public static final class SecondaryActionCallback implements Function1 {
      public final Vec3 position;
      public final double amount;

      public SecondaryActionCallback(Vec3 position2, double amount2) {
         this.position = position2;
         this.amount = amount2;
      }

      public final Boolean computeDistance(Entity entity) {
         return entity.position().distanceTo(this.position) < this.amount;
      }

      @Override
      public Object invoke(Object obj) {
         return this.computeDistance((Entity)obj);
      }
   }
}
