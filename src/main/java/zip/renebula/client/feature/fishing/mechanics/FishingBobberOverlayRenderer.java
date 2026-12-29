package zip.renebula.client.feature.fishing.mechanics;

import java.util.ArrayList;
import java.util.List;
import kotlin.collections.CollectionsKt;
import me.kbrewster.eventbus.Subscribe;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import zip.renebula.client.event.RenderEvents.Render3DEvent;
import zip.renebula.client.feature.combat.CombatWeaponHelper;
import zip.renebula.client.util.player.MinecraftAccessor;
import zip.renebula.client.util.render.ColorUtil;
import zip.renebula.client.util.render.WorldRender3D;

import zip.renebula.client.feature.fishing.FishingMacroFeature;
public final class FishingBobberOverlayRenderer {
   public static final FishingBobberOverlayRenderer INSTANCE = new FishingBobberOverlayRenderer();

   @Subscribe
   public final void onRender3DEvent(Render3DEvent render3DEvent) {
      if (FishingMacroFeature.INSTANCE.getFishingRodPrediction()) {
         LocalPlayer player = MinecraftAccessor.getPlayer();
         if (player != null) {
            LocalPlayer player2 = player;
            if (player2.fishing == null) {
               if (CombatWeaponHelper.INSTANCE.isWeaponReady()) {
                  ClientLevel level = MinecraftAccessor.getLevel();
                  if (level != null) {
                     ClientLevel level2 = level;
                     List list = new ArrayList();
                     BobberTrajectorySimulator bobberTrajectorySimulator = new BobberTrajectorySimulator(level2, player2, player2.getYRot(), player2.getXRot(), player2.getEyePosition(render3DEvent.getTickDelta()));
                     byte sizeDp = 50;

                     for (int i = 0; i < sizeDp; i++) {
                        bobberTrajectorySimulator.updateTrajectorySimulatorSafe();
                        list.add(new Vec3(bobberTrajectorySimulator.getThreshold(), bobberTrajectorySimulator.getCurrentThreshold(), bobberTrajectorySimulator.getSecondaryThreshold()));
                     }

                     WorldRender3D.INSTANCE.handleRenderDEventAlt(render3DEvent, list, FishingMacroFeature.INSTANCE.getFishingRodPredictionTracerColor(), 3.0, false);
                     Vec3 vec = (Vec3)CollectionsKt.last(list);
                     AABB bounds = new AABB(vec.x - 0.1, vec.y - 0.1, vec.z - 0.1, vec.x + 0.1, vec.y + 0.1, vec.z + 0.1);
                     WorldRender3D.handleWorldRender(
                        WorldRender3D.INSTANCE,
                        render3DEvent,
                        bounds,
                        ColorUtil.withAlpha(FishingMacroFeature.INSTANCE.getFishingRodPredictionHitColor(), 128),
                        FishingMacroFeature.INSTANCE.getFishingRodPredictionHitColor(),
                        0.0,
                        false,
                        false,
                        8,
                        null
                     );
                  }
               }
            }
         }
      }
   }
}
