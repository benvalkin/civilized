package com.uncreated.civilized.core.building.bounds.detection;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;

/**
 * Detects the body of water closest to where the player clicked. The clicked position may be shore, or on the water
 * body itself. Lakes and oceans can be endless, so only the water around that spot is included.
 */
public class WaterDetector extends BoundsDetector {

   /** How far the water can stretch out from where it was clicked, along either horizontal axis. */
   private static final int MAX_DISTANCE = 10;
   /** How deep the bounds can go. Has to be at least as deep as fishing spots are required to be. */
   private static final int MAX_DEPTH = 5;
   private static final int WATER_SEARCH_DISTANCE = 4;
   /** This many blocks above the water's surface are included in the building bounds (signs may be palced here). */
   private static final int SPACE_ABOVE_WATER = 2;

   @Override
   public BoundsDetectionResult detect(BlockPos start, Level level) {

      Optional<BlockPos> closestSurface = findClosestSurface(start, level);
      // just above the water, since villagers may travel to the center of the building
      Room water = new Room(closestSurface.map(BlockPos::above).orElse(start.immutable()));
      if (closestSurface.isPresent())
         bfsDetectWater(water, closestSurface.get(), level);

      return new BoundsDetectionResult(new LinkedList<>(List.of(water)), water);
   }

   private static void bfsDetectWater(Room water, BlockPos first, Level level) {
      water.passableBlocks().add(first.above(SPACE_ABOVE_WATER));

      Deque<BlockPos> toSearch = new ArrayDeque<>();
      toSearch.add(first);
      water.validFloorBlocks().add(first);

      while (!toSearch.isEmpty()) {
         BlockPos surface = toSearch.poll();
         addWaterColumn(water, surface, level);

         for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = surface.relative(direction);

            int xDistanceFromStart = Math.abs(neighbour.getX() - first.getX());
            int zDistanceFromStart = Math.abs(neighbour.getZ() - first.getZ());
            boolean tooFar = xDistanceFromStart > MAX_DISTANCE || zDistanceFromStart > MAX_DISTANCE;

            if (tooFar || !isWaterSurface(level, neighbour))
               continue;

            // surface water blocks are counted as 'valid water blocks' in the result
            if (water.validFloorBlocks().add(neighbour))
               toSearch.add(neighbour);
         }
      }
   }

   private static void addWaterColumn(Room water, BlockPos surface, Level level) {
      for (int depth = 0; depth < MAX_DEPTH; depth++) {
         BlockPos pos = surface.below(depth);
         if (!isWater(level, pos))
            return;
         water.passableBlocks().add(pos);
      }
   }

   private static Optional<BlockPos> findClosestSurface(BlockPos start, Level level) {
      BlockPos pos = start;
      while (isWater(level, pos) && isWater(level, pos.above()))
         // player might have click a block deep underwater - we need to find its surface
         pos = pos.above();
      if (isWaterSurface(level, pos))
         return Optional.of(pos.immutable());

      // goes through the closest positions first
      for (BlockPos nearby : BlockPos
            .withinManhattan(start, WATER_SEARCH_DISTANCE, WATER_SEARCH_DISTANCE, WATER_SEARCH_DISTANCE)) {
         if (isWaterSurface(level, nearby))
            return Optional.of(nearby.immutable());
      }
      return Optional.empty();
   }

   private static boolean isWaterSurface(Level level, BlockPos pos) {
      return isWater(level, pos) && level.getBlockState(pos.above()).isAir();
   }

   private static boolean isWater(Level level, BlockPos pos) {
      return level.isLoaded(pos) && level.getFluidState(pos).is(FluidTags.WATER);
   }
}
