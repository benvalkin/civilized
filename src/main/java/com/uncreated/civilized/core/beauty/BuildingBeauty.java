package com.uncreated.civilized.core.beauty;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.core.StoreOperation;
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
      Optional<RoomBeauty> mostBeautifulRoom = findMostBeautifulRoom();
      if (mostBeautifulRoom.isEmpty())
         return; // no rooms were detected, so keep the previous beauty

      float beauty = mostBeautifulRoom.get().value();
      if (building.getLastKnownBeauty() != null && beauty == building.getLastKnownBeauty())
         return;

      building.setLastKnownBeauty(beauty);
      ServerBuildingsStore.INSTANCE.replicateChange(building, StoreOperation.UPDATE);
      ServerBuildingsStore.INSTANCE.setDirty();
   }

   private Optional<RoomBeauty> findMostBeautifulRoom() {
      RoomBeauty mostBeautiful = null;
      for (RoomBeauty room : roomBeauty) {
         if (mostBeautiful == null || room.value() > mostBeautiful.value())
            mostBeautiful = room;
      }
      return Optional.ofNullable(mostBeautiful);
   }

   public Optional<RoomBeauty> findEnclosingRoom(BlockPos pos) {
      return roomBeauty.stream().filter(r -> r.getBounds().contains(Vec3.atCenterOf(pos))).findFirst();
   }
}
