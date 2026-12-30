package com.uncreated.civilized.core.beauty;

import java.util.function.Consumer;

import com.uncreated.civilized.core.building.bounds.detection.Room;
import lombok.Getter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RoomBeauty extends BeautyCluster {

   @Getter
   private final AABB bounds;

   public RoomBeauty(Room room, long currentGameTime) {
      super(room.origin(), currentGameTime);
      bounds = room.createBounds();
   }

   @Override
   public void enumerateBlocks(Level level, Consumer<BlockState> action) {
      bfsTraverseVisibleBlocks(level, this.blockPos, n -> bounds.contains(Vec3.atCenterOf(n)), action);
   }
}
