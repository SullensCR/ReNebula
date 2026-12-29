package zip.renebula.client.feature.combat.weapons;

import net.minecraft.world.entity.LivingEntity;

import zip.renebula.client.feature.combat.core.CombatStrategy;
public interface CombatTargetFinder {
   LivingEntity findBestEntity(CombatStrategy combatStrategy);

   LivingEntity resolveAttackEntity(LivingEntity livingEntity, CombatStrategy combatStrategy);
}
