package com.uncreated.civilized.core.beauty;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

@Accessors(fluent = true)
@Getter
public class BeautyCluster {

   public static final float CLUSTER_RANGE_MANHATTAN = 10;
   public static final int CACHE_LIFETIME = 30 * 20;

   private float value;
   private final BlockPos blockPos;
   private long lastUpdatedTime;

   public BeautyCluster(BlockPos blockPos, long currentGameTime) {
      this.value = 0;
      this.blockPos = blockPos;
      this.lastUpdatedTime = currentGameTime;
   }

   public void recompute(Level level, long currentGameTime) {
      Queue<BlockPos> queue = new ArrayDeque<>();
      queue.add(blockPos);

      float totalBeauty = 0;

      HashSet<BlockPos> visited = new HashSet<>();

      // BFS traversal
      while (!queue.isEmpty()) {
         BlockPos pos = queue.poll();

         for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            // use chessboard over manhattan distance. Manhattan in 3d is not the same as 2d, and produces a diamond
            // shape. Chessboard distance is what we want. It's also a bit faster
            if (blockPos.distChessboard(neighbour) > CLUSTER_RANGE_MANHATTAN)
               continue;

            boolean alreadyVisited = !visited.add(neighbour);
            if (alreadyVisited)
               continue;

            BlockState neighborState = level.getBlockState(neighbour);
            if (!neighborState.isAir()) // neighbor is a solid or decoration block, so it may have a beauty value
               totalBeauty += BeautyValues.getBeautyValue(neighborState);

            // we only explore non-solid blocks so that we don't pass through building walls
            if (!neighborState.isSolid())
               queue.add(neighbour);
         }
      }

      value = totalBeauty;
      lastUpdatedTime = currentGameTime;
   }

   public boolean isStale(long currentGameTime) {
      return currentGameTime - lastUpdatedTime >= CACHE_LIFETIME;
   }
}
