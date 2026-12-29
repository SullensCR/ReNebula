package zip.renebula.client.module.combat;

import androidx.compose.ui.graphics.Color;
import androidx.compose.ui.graphics.ColorKt;
import java.util.List;
import kotlin.collections.CollectionsKt;
import zip.renebula.client.feature.combat.healing.AutoHealFeature;
import zip.renebula.client.feature.combat.core.AutoSaltFeature;
import zip.renebula.client.feature.combat.core.CombatDebugCommand;
import zip.renebula.client.feature.combat.CombatMacroFeature;
import zip.renebula.client.feature.combat.FireVeilController;
import zip.renebula.client.feature.combat.core.FlamingFlayController;
import zip.renebula.client.model.Role;
import zip.renebula.client.module.FeatureModule;

import zip.renebula.client.ui.compose.facade.ComposeGraphics;
public final class CombatModule extends FeatureModule {
   public static final CombatModule INSTANCE = new CombatModule();
   public static final String SWORDS_LABEL = "swords";
   public static final long timestamp = ColorKt.Color(4293950024L);
   public static final Role requiredRole = Role.Premium;
   public static List items;
   public static List ITEMS;
   @Override
   public Role getRequiredRole() {
      return requiredRole;
   }

   public long getTimestamp() {
      return timestamp;
   }

   @Override
   public String getIconName() {
      return SWORDS_LABEL;
   }

   @Override
   public List getEventListeners() {
      ensureListsInitialized();
      return items;
   }

   @Override
   public Color getAccentColor() {
      return ComposeGraphics.colorBox(this.getTimestamp());
   }

   @Override
   public List getMacros() {
      return CollectionsKt.listOf(CombatMacroFeature.INSTANCE);
   }

   @Override
   public List getFeatures() {
      ensureListsInitialized();
      return ITEMS;
   }

   public CombatModule() {
      super("Combat", "Combat Module", "Mob grinding macro for any weapon type, with zombie, spider, zealot, ghost and wolf presets.");
   }



   private static volatile boolean listsInitialized = false;

   private static synchronized void ensureListsInitialized() {
      if (listsInitialized) {
         return;
      }
         ITEMS = CollectionsKt.listOf(CombatDebugCommand.INSTANCE);
         Object[] objs = new Object[]{FireVeilController.INSTANCE, FlamingFlayController.INSTANCE, AutoHealFeature.INSTANCE, AutoSaltFeature.INSTANCE};
         items = CollectionsKt.listOf(objs);
      listsInitialized = true;
   }
}
