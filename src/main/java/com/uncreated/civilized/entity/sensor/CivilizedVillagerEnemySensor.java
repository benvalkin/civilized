package com.uncreated.civilized.entity.sensor;

import com.google.common.collect.ImmutableMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.NearestVisibleLivingEntitySensor;

public class CivilizedVillagerEnemySensor extends NearestVisibleLivingEntitySensor {
   private static final ImmutableMap<EntityType<?>, Float> ACCEPTABLE_DISTANCE_FROM_HOSTILES =
         ImmutableMap.<EntityType<?>, Float> builder()
               .put(EntityTypes.DROWNED, 32.0F)
               .put(EntityTypes.EVOKER, 32.0F)
               .put(EntityTypes.HUSK, 32.0F)
               .put(EntityTypes.ILLUSIONER, 32.0F)
               .put(EntityTypes.PILLAGER, 32.0F)
               .put(EntityTypes.RAVAGER, 32.0F)
               .put(EntityTypes.VINDICATOR, 32.0F)
               .put(EntityTypes.ZOGLIN, 32.0F)
               .put(EntityTypes.ZOMBIE, 32.0F)
               .put(EntityTypes.ZOMBIE_VILLAGER, 32.0F)
               .put(EntityTypes.SKELETON, 32.0F)
               .put(EntityTypes.SPIDER, 32.0F)
               .build();

   protected boolean isMatchingEntity(ServerLevel serverLevel, LivingEntity attacker, LivingEntity target) {
      return isHostile(target) && this.isClose(attacker, target) && isReachable(target);
   }

   private boolean isReachable(LivingEntity target) {
      return !target.isUnderWater();
   }

   private boolean isClose(LivingEntity attacker, LivingEntity target) {
      float f = (Float) ACCEPTABLE_DISTANCE_FROM_HOSTILES.get(target.getType());
      return target.distanceToSqr(attacker) <= (double) (f * f);
   }

   @Override
   protected MemoryModuleType<LivingEntity> getMemoryToSet() {
      return MemoryModuleType.NEAREST_HOSTILE;
   }

   public static boolean isHostile(LivingEntity entity) {
      return ACCEPTABLE_DISTANCE_FROM_HOSTILES.containsKey(entity.getType());
   }
}
