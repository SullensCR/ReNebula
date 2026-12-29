package zip.renebula.client.feature.combat.weapons;

import net.minecraft.world.entity.LivingEntity;

public final class CombatTargetExtensions {
   public static final EntityCombatTarget asCombatTarget(LivingEntity livingEntity) {
      return new EntityCombatTarget(livingEntity);
   }
}
