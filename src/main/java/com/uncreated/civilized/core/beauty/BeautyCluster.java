package com.uncreated.civilized.core.beauty;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.Consumer;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

@Accessors(fluent = true)
@Getter
public class BeautyCluster {

   public static final int CLUSTER_RADIUS = 10;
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
      value = 0;
      Map<Block, Integer> counts = new HashMap<>();
      bfsTraverseVisibleBlocks(level, blockState -> {
         BeautyValue bv = BeautyValues.getBeautyValue(blockState);
         int count = counts.getOrDefault(blockState.getBlock(), 0);
         float newBeautyContribution = (count + 1) * bv.value();
         if (newBeautyContribution <= bv.maxContribution()) {
            counts.merge(blockState.getBlock(), 1, Integer::sum);
            this.value += bv.value();
         }
      });
      lastUpdatedTime = currentGameTime;
   }

   /** Visits every block that can be reached from this cluster's position without passing through solid blocks. */
   public void bfsTraverseVisibleBlocks(Level level, Consumer<BlockState> action) {

      Queue<BlockPos> queue = new ArrayDeque<>();
      queue.add(blockPos);

      HashSet<BlockPos> visited = new HashSet<>();

      // BFS traversal
      while (!queue.isEmpty()) {
         BlockPos pos = queue.poll();

         for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            // use chessboard over manhattan distance. Manhattan in 3d is not the same as 2d, and produces a diamond
            // shape. Chessboard distance is what we want. It's also a bit faster
            if (blockPos.distChessboard(neighbour) > CLUSTER_RADIUS)
               continue;

            boolean alreadyVisited = !visited.add(neighbour);
            if (alreadyVisited)
               continue;

            BlockState neighborState = level.getBlockState(neighbour);
            if (!neighborState.isAir()) // neighbor is a solid or decoration block, so it may have a beauty value
               action.accept(neighborState);

            // we only explore non-solid blocks so that we don't pass through building walls
            if (!neighborState.isSolid())
               queue.add(neighbour);
         }
      }
   }

   public boolean isStale(long currentGameTime) {
      return currentGameTime - lastUpdatedTime >= CACHE_LIFETIME;
   }

   /** @return every kind of block that affects the cluster's beauty, ordered by the ones that affect it the most */
   public List<Contribution> findContributions(ServerLevel level) {
      Map<Block, Integer> counts = new HashMap<>();
      this.bfsTraverseVisibleBlocks(level, blockState -> counts.merge(blockState.getBlock(), 1, Integer::sum));

      List<Contribution> contributions = new ArrayList<>();
      counts.forEach((block, count) -> {
         BeautyValue bv = BeautyValues.getBeautyValue(block.defaultBlockState());
         if (bv.value() != 0)
            contributions.add(new Contribution(block, count, bv.value()));
      });

      contributions.sort(Comparator.comparingDouble(contribution -> -Math.abs(contribution.total())));
      return contributions;
   }
}
