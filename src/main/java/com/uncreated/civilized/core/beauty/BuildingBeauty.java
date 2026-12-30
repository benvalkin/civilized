package com.uncreated.civilized.core.beauty;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.bounds.detection.Room;
import com.uncreated.civilized.core.building.placement.BuildingRoomDetection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import static com.uncreated.civilized.core.beauty.BeautyCluster.CACHE_LIFETIME;

public class BuildingBeauty {

   private final Building building;
   private final List<RoomBeauty> roomBeauty;
   private long lastUpdatedTime;

   public BuildingBeauty(Building building, long currentGameTime) {
      this.building = building;
      this.lastUpdatedTime = currentGameTime;
      this.roomBeauty = new LinkedList<>();
   }

   public void recompute(Level level, long currentGameTime) {
      BuildingRoomDetection.Result result =
            BuildingRoomDetection.detect(level, building.getBuildingType(), building.getBounds().getCenter());

      roomBeauty.clear();
      if (result instanceof BuildingRoomDetection.Detected detected) {
         for (Room room : detected.rooms()) {
            RoomBeauty roomBeauty = new RoomBeauty(room, level.getGameTime());
            this.roomBeauty.add(roomBeauty);
         }
      }

      lastUpdatedTime = currentGameTime;
   }

   public final boolean isStale(long currentGameTime) {
      return currentGameTime - lastUpdatedTime >= CACHE_LIFETIME;
   }

   public Optional<RoomBeauty> findEnclosingRoom(BlockPos pos) {
      return roomBeauty.stream().filter(r -> r.getBounds().contains(Vec3.atCenterOf(pos))).findFirst();
   }

   public float getAverageRoomBeauty() {
      return (float) roomBeauty.stream().mapToDouble(f -> f.value).sum() / roomBeauty.size();
   }
}
