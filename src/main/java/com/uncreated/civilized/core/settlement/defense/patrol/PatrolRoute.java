package com.uncreated.civilized.core.settlement.defense.patrol;

import java.util.List;

import net.minecraft.core.BlockPos;

public record PatrolRoute(List<BlockPos> waypoints) {

   public int size() {
      return waypoints.size();
   }

   public BlockPos waypoint(int index) {
      return waypoints.get(Math.floorMod(index, waypoints.size()));
   }

   /**
    * Spreads patrollers sharing this route evenly around it, so that they don't all walk it in a clump.
    *
    * @param patrollerIndex
    *           this patroller's position among everyone patrolling the route
    */
   public int startIndexFor(int patrollerIndex, int patrollerCount) {
      if (patrollerCount <= 0)
         return 0;

      return patrollerIndex * waypoints.size() / patrollerCount;
   }
}
