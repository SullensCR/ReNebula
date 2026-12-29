package zip.renebula.client.module.general;

import java.util.List;
import kotlin.collections.CollectionsKt;
import zip.renebula.client.feature.FeatureBase;
import zip.renebula.client.feature.visuals.overlay.AntiDebuffFeature;
import zip.renebula.client.feature.visuals.camera.CameraPerspectiveFeature;
import zip.renebula.client.feature.visuals.hud.CrosshairIndicatorFeature;
import zip.renebula.client.feature.visuals.overlay.CustomBlockHighlightFeature;
import zip.renebula.client.feature.visuals.hud.CustomChatFeature;
import zip.renebula.client.feature.visuals.overlay.CustomEspFeature;
import zip.renebula.client.feature.visuals.hud.CustomGifHudFeature;
import zip.renebula.client.feature.visuals.hud.CustomScoreboardFeature;
import zip.renebula.client.feature.visuals.environment.CustomSkyFeature;
import zip.renebula.client.feature.visuals.environment.CustomWeatherFeature;
import zip.renebula.client.feature.visuals.environment.DisableWeatherFeature;
import zip.renebula.client.feature.visuals.overlay.EtherwarpOverlayFeature;
import zip.renebula.client.feature.visuals.camera.FreeCamFeature;
import zip.renebula.client.feature.visuals.camera.FreeLookFeature;
import zip.renebula.client.feature.visuals.environment.FullBrightFeature;
import zip.renebula.client.feature.visuals.camera.HandChamsFeature;
import zip.renebula.client.feature.visuals.overlay.HideDamageTextFeature;
import zip.renebula.client.feature.visuals.overlay.HideEntityFireFeature;
import zip.renebula.client.feature.visuals.overlay.HideParticlesFeature;
import zip.renebula.client.feature.visuals.hud.HideStatusEffectsFeature;
import zip.renebula.client.feature.visuals.hud.InventoryPreviewFeature;
import zip.renebula.client.feature.visuals.camera.ItemAnimationsFeature;
import zip.renebula.client.feature.visuals.hud.LagDetectorFeature;
import zip.renebula.client.feature.visuals.camera.MotionBlurFeature;
import zip.renebula.client.feature.visuals.MusicHudFeature;
import zip.renebula.client.feature.visuals.overlay.NickProtectFeature;
import zip.renebula.client.feature.visuals.camera.PlayerModelScalingFeature;
import zip.renebula.client.feature.visuals.overlay.ProfileIdProtectFeature;
import zip.renebula.client.feature.visuals.hud.StatusHudFeature;
import zip.renebula.client.module.FeatureModule;

public final class VisualsModule extends FeatureModule {
   public static final VisualsModule INSTANCE = new VisualsModule();
   public static final String PALETTE = "palette";
   public static List items;
   @Override
   public String getIconName() {
      return PALETTE;
   }

   @Override
   public List getEventListeners() {
      ensureListsInitialized();
      return items;
   }

   @Override
   public void unregisterFeatures() {
      CustomGifHudFeature.INSTANCE.updateStatePrimary();
      super.unregisterFeatures();
   }

   public VisualsModule() {
      super("General", "Visuals", "Client-side visual tweaks, camera tools, ESP and HUD widgets.");
   }



   private static volatile boolean listsInitialized = false;

   private static synchronized void ensureListsInitialized() {
      if (listsInitialized) {
         return;
      }
         FeatureBase[] featureBases = new FeatureBase[]{
            StatusHudFeature.INSTANCE,
            CustomScoreboardFeature.INSTANCE,
            CustomChatFeature.INSTANCE,
            LagDetectorFeature.INSTANCE,
            MusicHudFeature.INSTANCE,
            InventoryPreviewFeature.INSTANCE,
            CustomGifHudFeature.INSTANCE,
            CrosshairIndicatorFeature.INSTANCE,
            CustomBlockHighlightFeature.INSTANCE,
            EtherwarpOverlayFeature.INSTANCE,
            FreeCamFeature.INSTANCE,
            FreeLookFeature.INSTANCE,
            CameraPerspectiveFeature.INSTANCE,
            AntiDebuffFeature.INSTANCE,
            HideStatusEffectsFeature.INSTANCE,
            FullBrightFeature.INSTANCE,
            DisableWeatherFeature.INSTANCE,
            HideParticlesFeature.INSTANCE,
            HideDamageTextFeature.INSTANCE,
            HideEntityFireFeature.INSTANCE,
            ItemAnimationsFeature.INSTANCE,
            HandChamsFeature.INSTANCE,
            MotionBlurFeature.INSTANCE,
            CustomSkyFeature.INSTANCE,
            CustomWeatherFeature.INSTANCE,
            PlayerModelScalingFeature.INSTANCE,
            CustomEspFeature.INSTANCE,
            NickProtectFeature.INSTANCE,
            ProfileIdProtectFeature.INSTANCE
         };
         items = CollectionsKt.listOf(featureBases);
      listsInitialized = true;
   }
}
