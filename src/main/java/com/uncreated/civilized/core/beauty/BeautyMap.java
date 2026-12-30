package com.uncreated.civilized.core.beauty;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.bounds.detection.BoundsDetector;
import com.uncreated.civilized.util.datastructure.BoundedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;

public class BeautyMap {

   private final Map<Vec3i, BeautyCluster> clusters;
   private final Map<UUID, BuildingBeauty> buildings;

   public BeautyMap() {
      clusters = new BoundedHashMap<>(500);
      buildings = new HashMap<>();
   }

   /** @return the beauty of the room at this position, or of the outdoor surroundings if it isn't in a room */
   public float getBeautyAt(BlockPos pos, Level level) {
      Optional<RoomBeauty> room = findRoomBeautyAt(pos, level);
      return room.map(BeautyCluster::value).orElseGet(() -> getOutdoorBeautyAt(pos, level));
   }

   public Optional<RoomBeauty> findRoomBeautyAt(BlockPos pos, Level level) {
      if (BoundsDetector.isOutside(level, pos))
         return Optional.empty();

      Optional<Building> building = ServerBuildingsStore.INSTANCE.findEnclosingBuilding(pos, level);
      if (building.isEmpty())
         return Optional.empty();

      Optional<BuildingBeauty> buildingBeauty = getBuildingBeauty(building.get(), level);
      if (buildingBeauty.isEmpty())
         return Optional.empty();

      return buildingBeauty.get().findEnclosingRoom(pos);
   }

   public float getOutdoorBeautyAt(BlockPos pos, Level level) {

      Vec3i clusterCoord =
            new Vec3i(getClusterCoord(pos.getX()), getClusterCoord(pos.getY()), getClusterCoord(pos.getZ()));

      @Nullable
      BeautyCluster cluster = clusters.get(clusterCoord);

      long gameTime = level.getGameTime();
      if (cluster == null) {
         cluster = new BeautyCluster(pos, gameTime);
         cluster.recompute(level, gameTime);
         clusters.put(clusterCoord, cluster);
      } else if (cluster.isStale(gameTime)) {
         cluster.recompute(level, gameTime);
      }

      return cluster.value();
   }

   private static int getClusterCoord(int blockPosCoord) {
      return Math.floorDiv(blockPosCoord, BeautyCluster.CLUSTER_RADIUS);
   }

   public Optional<BuildingBeauty> getBuildingBeauty(Building building, Level level) {

      if (!building.getBuildingType().detectionType().autoDetected())
         return Optional.empty(); // building beauty is only supported for buildings with auto-detected bounds. The
                                  // detector will throw an exception otherwise

      @Nullable
      BuildingBeauty buildingBeauty = buildings.get(building.getBuildingId());

      long gameTime = level.getGameTime();
      if (buildingBeauty == null) {
         buildingBeauty = new BuildingBeauty(building, gameTime);
         buildingBeauty.recompute(level, gameTime);
         buildings.put(building.getBuildingId(), buildingBeauty);
      } else if (buildingBeauty.isStale(gameTime)) {
         buildingBeauty.recompute(level, gameTime);
      }

      return Optional.of(buildingBeauty);
   }
}
