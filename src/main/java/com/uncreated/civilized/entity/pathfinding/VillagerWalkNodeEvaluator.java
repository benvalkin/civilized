package com.uncreated.civilized.entity.pathfinding;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** The same as the vanilla {@link WalkNodeEvaluator}, except that fence gates are treated like doors. */
public class VillagerWalkNodeEvaluator extends WalkNodeEvaluator {

   @Override
   public PathType getPathType(PathfindingContext context, int x, int y, int z) {
      BlockState blockState = context.getBlockState(new BlockPos(x, y, z));
      if (blockState.is(BlockTags.FENCE_GATES, b -> b.getBlock() instanceof FenceGateBlock)) {
         if (blockState.getValue(FenceGateBlock.OPEN))
            return PathType.DOOR_OPEN;

         return PathType.DOOR_WOOD_CLOSED;
      }

      return super.getPathType(context, x, y, z);
   }
}
