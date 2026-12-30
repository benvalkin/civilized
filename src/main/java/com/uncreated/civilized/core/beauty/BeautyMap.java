package com.uncreated.civilized.core.beauty;

import java.util.Map;
import javax.annotation.Nullable;

import com.uncreated.civilized.util.datastructure.BoundedHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;

public class BeautyMap {

   private final Map<Vec3i, BeautyCluster> clusters;

   public BeautyMap() {
      clusters = new BoundedHashMap<>(500);
   }

   public float getBeautyAt(BlockPos pos, Level level) {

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
      return Math.floorDiv(blockPosCoord, Math.round(BeautyCluster.CLUSTER_RANGE_MANHATTAN / 2));
   }
}
