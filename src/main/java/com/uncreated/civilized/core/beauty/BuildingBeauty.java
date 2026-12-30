package com.uncreated.civilized.core.beauty;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.bounds.detection.Room;
import com.uncreated.civilized.core.building.placement.BuildingRoomDetection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BuildingBeauty extends ACacheNode {

   private final Building building;
   private final List<RoomBeauty> roomBeauty;

   public BuildingBeauty(Building building, long currentGameTime) {
      super(currentGameTime);
      this.building = building;
      this.roomBeauty = new LinkedList<>();
   }

   public void recompute(Level level, long currentGameTime) {

      BuildingRoomDetection.Result result =
            BuildingRoomDetection.detect(level, building.getBuildingType(), building.getBounds().getCenter());

      roomBeauty.clear();
      if (result instanceof BuildingRoomDetection.Detected detected) {
         for (Room room : detected.rooms()) {
            RoomBeauty roomBeauty = new RoomBeauty(room, level.getGameTime());
            roomBeauty.recompute(level, currentGameTime);
            this.roomBeauty.add(roomBeauty);
         }
      }

      updateLastKnownBeauty();
      commitUpdate(currentGameTime);
   }

   private void updateLastKnownBeauty() {
      if (roomBeauty.isEmpty())
         return;

      float beauty = getAverageRoomBeauty();
      if (beauty == building.getLastKnownBeauty())
         return;

      building.setLastKnownBeauty(beauty);
      ServerBuildingsStore.INSTANCE.setDirty();
   }

   public Optional<RoomBeauty> findEnclosingRoom(BlockPos pos) {
      return roomBeauty.stream().filter(r -> r.getBounds().contains(Vec3.atCenterOf(pos))).findFirst();
   }

   private float getAverageRoomBeauty() {
      return (float) roomBeauty.stream().mapToDouble(f -> f.value).sum() / roomBeauty.size();
   }
}
