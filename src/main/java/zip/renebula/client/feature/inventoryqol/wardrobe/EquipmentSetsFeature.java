package zip.renebula.client.feature.inventoryqol.wardrobe;

import zip.renebula.client.config.ConfigManager;
import zip.renebula.client.module.general.InventoryQolModule;
import zip.renebula.client.skyblock.wardrobe.WardrobeSlot;

import zip.renebula.client.feature.inventoryqol.presets.ui.AbstractPresetOverlayFeature;
public final class EquipmentSetsFeature extends AbstractPresetOverlayFeature {
   public static final EquipmentSetsFeature INSTANCE = new EquipmentSetsFeature();

   @Override
   public void equipPresetSlot(WardrobeSlot wardrobeSlot, boolean flag) {
      WornEquipmentTracker.INSTANCE.applyItems(wardrobeSlot.getArmorItems(), flag);
   }

   public EquipmentSetsFeature() {
      super(
         ConfigManager.getOrCreateCategoryWithDefaults(InventoryQolModule.INSTANCE.getConfigManager(), "Equipment", null, 2, null),
         "Equipment Sets",
         "Equipment",
         "equipment menu",
         "equipment",
         "equipment",
         false
      );
   }

   @Override
   public Boolean canEquipPresetEntry(AbstractPresetOverlayFeature.ItemsHolder itemsHolder2) {
      return true;
   }
}
