package com.uncreated.civilized.core.settlement.defense.patrol;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Computes and stores the routes that each military post's soldiers patrol. Each military building is assigned a patrol
 * route for its soldiers to patrol. Guard Post patrol routes visit buildings near the guard post, and Barracks patrol
 * routes visit buildings across the whole settlement.
 */
public class PatrolRouteMap {

   /** How far from a guard post, in blocks, the buildings its guards patrol can be. */
   public static final int GUARD_POST_PATROL_RADIUS = 32;
   /** How far outside a building's bounds its waypoint is, in blocks. */
   private static final double WAYPOINT_MARGIN = 2;
   /** Fewer waypoints than this isn't much of a patrol, so soldiers stay on standby instead. */
   private static final int MIN_WAYPOINTS = 2;
   /** Routes are rebuilt this often, to pick up buildings that were added, removed or resized. */
   private static final long ROUTE_REFRESH_TICKS = 60 * 20;

   private record CachedRoute(Optional<PatrolRoute> route, long builtAt) {
   }

   private final LoadedSettlement settlement;
   private final Map<UUID, CachedRoute> routesByPost = new HashMap<>();

   public PatrolRouteMap(LoadedSettlement settlement) {
      this.settlement = settlement;
   }

   public Optional<PatrolRoute> routeFor(LoadedBuilding post, long gameTime) {
      UUID postId = post.getBuilding().getBuildingId();
      CachedRoute cached = routesByPost.get(postId);
      if (cached != null && gameTime - cached.builtAt() < ROUTE_REFRESH_TICKS)
         return cached.route();

      Optional<PatrolRoute> route = buildRoute(post.getBuilding());
      routesByPost.put(postId, new CachedRoute(route, gameTime));
      return route;
   }

   private Optional<PatrolRoute> buildRoute(Building post) {
      List<Building> buildings = findPatrolledBuildings(post);
      if (buildings.size() < MIN_WAYPOINTS)
         return Optional.empty();

      Vec3 centre = averageCentre(buildings);
      List<BlockPos> waypoints = new ArrayList<>();
      for (Building building : buildings) {
         Optional<BlockPos> waypoint = findWaypointOutside(building, centre);
         waypoint.ifPresent(waypoints::add);
      }

      if (waypoints.size() < MIN_WAYPOINTS)
         return Optional.empty();

      // going round in order of angle makes the route a loop around the settlement rather than a zig-zag across it
      waypoints.sort(Comparator.comparingDouble(pos -> Math.atan2(pos.getZ() - centre.z, pos.getX() - centre.x)));
      return Optional.of(new PatrolRoute(List.copyOf(waypoints)));
   }

   private List<Building> findPatrolledBuildings(Building post) {
      boolean guardPost = post.getBuildingType() == BuildingTypes.GUARD_POST;
      BlockPos postPos = post.getBlockPos();

      List<Building> buildings = new ArrayList<>();
      for (LoadedBuilding loaded : settlement.getLoadedBuildings()) {
         Building building = loaded.getBuilding();
         if (guardPost && horizontalDistanceSqr(postPos, building.getBlockPos()) > GUARD_POST_PATROL_RADIUS
               * GUARD_POST_PATROL_RADIUS)
            continue;

         buildings.add(building);
      }
      return buildings;
   }

   private static long horizontalDistanceSqr(BlockPos a, BlockPos b) {
      long dx = a.getX() - b.getX();
      long dz = a.getZ() - b.getZ();
      return dx * dx + dz * dz;
   }

   private static Vec3 averageCentre(List<Building> buildings) {
      double x = 0;
      double z = 0;
      for (Building building : buildings) {
         x += building.getBlockPos().getX() + 0.5;
         z += building.getBlockPos().getZ() + 0.5;
      }
      return new Vec3(x / buildings.size(), 0, z / buildings.size());
   }

   /**
    * Finds a spot just outside the building, on the side facing away from the route's centre, so that the route goes
    * around the outside of the buildings rather than through them.
    */
   private Optional<BlockPos> findWaypointOutside(Building building, Vec3 routeCentre) {
      AABB bounds = building.getBounds().getEncapsulatingAABB().inflate(WAYPOINT_MARGIN, 0, WAYPOINT_MARGIN);
      Vec3 buildingCentre = bounds.getCenter();

      double dx = buildingCentre.x - routeCentre.x;
      double dz = buildingCentre.z - routeCentre.z;
      double length = Math.sqrt(dx * dx + dz * dz);
      // the building in the middle of the route has no outward side, so any side will do
      if (length < 1) {
         dx = 1;
         dz = 0;
      } else {
         dx /= length;
         dz /= length;
      }

      // distance along the outward direction until leaving the inflated bounds
      double exitX = dx == 0 ? Double.MAX_VALUE : bounds.getXsize() / 2 / Math.abs(dx);
      double exitZ = dz == 0 ? Double.MAX_VALUE : bounds.getZsize() / 2 / Math.abs(dz);
      double exit = Math.min(exitX, exitZ);

      int x = (int) Math.floor(buildingCentre.x + dx * exit);
      int z = (int) Math.floor(buildingCentre.z + dz * exit);
      // the ground found below would be the other building's roof, which can't be reached
      if (isInsideAnyBuilding(x, z))
         return Optional.empty();

      Level level = settlement.getLevel();
      if (!level.hasChunkAt(new BlockPos(x, (int) bounds.minY, z)))
         return Optional.empty();

      BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
      if (!level.getFluidState(ground.below()).isEmpty())
         return Optional.empty();

      return Optional.of(ground);
   }

   private boolean isInsideAnyBuilding(int x, int z) {
      for (LoadedBuilding loaded : settlement.getLoadedBuildings()) {
         AABB bounds = loaded.getBuilding().getBounds().getEncapsulatingAABB();
         if (x + 0.5 > bounds.minX && x + 0.5 < bounds.maxX && z + 0.5 > bounds.minZ && z + 0.5 < bounds.maxZ)
            return true;
      }
      return false;
   }
}
