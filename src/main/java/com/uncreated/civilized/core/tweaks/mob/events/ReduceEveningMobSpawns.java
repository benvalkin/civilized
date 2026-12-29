package com.uncreated.civilized.core.tweaks.mob.events;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.bounds.detection.BoundsDetector;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

@EventBusSubscriber
public class ReduceEveningMobSpawns {

   private static final float PREVENT_SPAWN_CHANCE = 0.8f;
   public static final int COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_RADIUS = 8;
   public static final int COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_DEPTH = 6;
   public static final int COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_HEIGHT = 16;
   // villagers are still out and about at this time, and only go to bed at 10pm
   private static final int START_TIME = WorkShift.CLOCK_6PM;
   private static final int END_TIME = WorkShift.CLOCK_11PM;

   @SubscribeEvent
   public static void reduceEveningMobSpawns(MobSpawnEvent.SpawnPlacementCheck event) {
      if (event.getSpawnType() != EntitySpawnReason.NATURAL
            || event.getEntityType().getCategory() != MobCategory.MONSTER
            || !(event.getLevel() instanceof ServerLevel level))
         return;

      if (!event.getDefaultResult())
         return; // can't spawn here anyway

      long timeOfDay = level.getOverworldClockTime() % 24000;
      if (timeOfDay < START_TIME || timeOfDay >= END_TIME)
         return; // all checks only apply after sunset until 11pm

      Optional<Settlement> settlement = ServerSettlementsStore.INSTANCE.findEnclosing(event.getPos(), level);
      if (settlement.isPresent()) {

         Set<Building> buildings = ServerBuildingsStore.INSTANCE.findForSettlement(settlement.get().getSettlementId());
         List<Building> nearbyBuildings = buildings.stream().filter(b -> {
            AABB aabb = b.getBounds().getEncapsulatingAABB();

            return aabb
                  .inflate(
                        COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_RADIUS,
                        0,
                        COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_RADIUS)
                  .setMinY(aabb.maxY + COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_DEPTH)
                  .setMaxY(aabb.maxY + COMPLETELY_DISABLE_SPAWNS_NEAR_BUILDING_HEIGHT)
                  .contains(Vec3.atCenterOf(event.getPos()));
         }).toList();

         // mob spawns are always completely blocked near buildings, even if they are inside or underground
         if (!nearbyBuildings.isEmpty()) {
            preventSpawn(event);
            return;
         }

         // for mobs spawning inside the settlement, we only prevent them if they are outside
         if (!BoundsDetector.isOutside(level, event.getPos()))
            return;

         if (event.getRandom().nextFloat() < PREVENT_SPAWN_CHANCE) {
            preventSpawn(event);
         }
      }
   }

   private static void preventSpawn(MobSpawnEvent.SpawnPlacementCheck event) {
      event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
   }
}
