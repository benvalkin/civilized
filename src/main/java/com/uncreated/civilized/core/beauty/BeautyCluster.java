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
import java.util.function.Predicate;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

@Accessors(fluent = true)
@Getter
public class BeautyCluster {

   public static final int CLUSTER_RADIUS = 10;
   public static final int CACHE_LIFETIME = 30 * 20;

   protected float value;
   protected final BlockPos blockPos;
   private long lastUpdatedTime;

   public BeautyCluster(BlockPos blockPos, long currentGameTime) {
      this.value = 0;
      this.blockPos = blockPos;
      this.lastUpdatedTime = currentGameTime;
   }

   public void recompute(Level level, long currentGameTime) {
      value = 0;
      for (Contribution contribution : computeContributions(level))
         value += contribution.total();

      lastUpdatedTime = currentGameTime;
   }

   public void enumerateBlocks(Level level, Consumer<BlockState> action) {
      bfsTraverseVisibleBlocks(level, this.blockPos, n -> this.blockPos.distChessboard(n) <= CLUSTER_RADIUS, action);
   }

   /** Visits every block that can be reached from this cluster's position without passing through solid blocks. */
   protected void bfsTraverseVisibleBlocks(Level level, BlockPos startingPos, Predicate<BlockPos> inclusionFilter, Consumer<BlockState> action) {

      Queue<BlockPos> queue = new ArrayDeque<>();
      queue.add(startingPos);

      HashSet<BlockPos> visited = new HashSet<>();

      // BFS traversal
      while (!queue.isEmpty()) {
         BlockPos pos = queue.poll();

         for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            // use chessboard over manhattan distance. Manhattan in 3d is not the same as 2d, and produces a diamond
            // shape. Chessboard distance is what we want. It's also a bit faster
            if (!inclusionFilter.test(neighbour))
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

   public final boolean isStale(long currentGameTime) {
      return currentGameTime - lastUpdatedTime >= CACHE_LIFETIME;
   }

   /** @return every kind of block that affects the cluster's beauty, ordered by the ones that affect it the most */
   public final List<Contribution> computeContributions(Level level) {
      Map<Block, Integer> counts = new HashMap<>();
      this.enumerateBlocks(level, blockState -> counts.merge(blockState.getBlock(), 1, Integer::sum));

      List<Contribution> contributions = new ArrayList<>();
      counts.forEach((block, count) -> {
         BeautyValue bv = BeautyValues.getBeautyValue(block.defaultBlockState());
         if (bv.value() != 0)
            contributions.add(new Contribution(block, count, bv));
      });

      contributions.sort(Comparator.comparingDouble(contribution -> -Math.abs(contribution.total())));
      return contributions;
   }
}
