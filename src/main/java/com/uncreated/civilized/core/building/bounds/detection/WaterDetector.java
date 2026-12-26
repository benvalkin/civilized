package com.uncreated.civilized.core.building.bounds.detection;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Detects an optimally-sized patch of water where the player clicked, which may be the shore or the water itself. The
 * detected bounds extend from the clicked position to the closest patch of water that's big enough, such that the
 * detected bounds don't extend too far on large bodies of water.
 */
public class WaterDetector extends BoundsDetector {

   public static final int WATER_PATCH_SIZE = 6;
   public static final int WATER_PATCH_DEPTH = 4;

   /** How far the water is explored horizontally from where it was clicked. */
   private static final int MAX_DISTANCE = 10;
   private static final int WATER_SEARCH_DISTANCE = 4;
   /** This many blocks above the water's surface are included in the building bounds (signs may be placed here). */
   private static final int SPACE_ABOVE_WATER = 3;

   @Override
   public BoundsDetectionResult detect(BlockPos start, Level level) {

      BlockPos clicked = start.immutable();
      Room water = new Room(clicked);

      Optional<BlockPos> closestSurface = findClosestSurface(clicked, level);
      if (closestSurface.isPresent()) {
         Set<BlockPos> surface = bfsDetectSurface(closestSurface.get(), level);
         BlockPos patch = findClosestWaterPatch(clicked, surface, level);
         if (patch == null)
            water.tooSmall(true);
         else
            addWaterUpToPatch(water, patch, surface);
      }

      // open water has no walls around it to include
      return new BoundsDetectionResult(new LinkedList<>(List.of(water)), water, 0);
   }

   private static Set<BlockPos> bfsDetectSurface(BlockPos first, Level level) {
      Set<BlockPos> surface = new LinkedHashSet<>();
      Deque<BlockPos> toSearch = new ArrayDeque<>();
      toSearch.add(first);
      surface.add(first);

      while (!toSearch.isEmpty()) {
         BlockPos current = toSearch.poll();

         for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = current.relative(direction);

            int xDistanceFromStart = Math.abs(neighbour.getX() - first.getX());
            int zDistanceFromStart = Math.abs(neighbour.getZ() - first.getZ());
            boolean tooFar = xDistanceFromStart > MAX_DISTANCE || zDistanceFromStart > MAX_DISTANCE;

            if (tooFar || !isWaterSurface(level, neighbour))
               continue;

            if (surface.add(neighbour))
               toSearch.add(neighbour);
         }
      }
      return surface;
   }

   /**
    * @return the lowest x and z corner of the water patch that results in the smallest bounds, or null if none of the
    *         water is big and deep enough
    */
   private static @Nullable BlockPos findClosestWaterPatch(BlockPos clicked, Set<BlockPos> surface, Level level) {
      Set<BlockPos> deepSurface = new HashSet<>();
      for (BlockPos pos : surface) {
         if (isDeepEnough(pos, level))
            deepSurface.add(pos);
      }

      BlockPos closest = null;
      int smallestArea = Integer.MAX_VALUE;
      double closestDistance = Double.MAX_VALUE;

      for (BlockPos corner : deepSurface) {
         BoundingBox bounds = createBoundsFromPosToWaterPatch(clicked, corner);
         int area = bounds.getXSpan() * bounds.getZSpan();
         // out of the patches that are just as good, prefer the one that's straight in front of the player
         double distance = corner.offset(WATER_PATCH_SIZE / 2, 0, WATER_PATCH_SIZE / 2).distSqr(clicked);
         if (area > smallestArea || (area == smallestArea && distance >= closestDistance))
            continue;

         if (!isWaterPatch(corner, deepSurface))
            continue;

         closest = corner;
         smallestArea = area;
         closestDistance = distance;
      }
      return closest;
   }

   private static boolean isDeepEnough(BlockPos surface, Level level) {
      for (int depth = 1; depth < WATER_PATCH_DEPTH; depth++) {
         if (!isWater(level, surface.below(depth)))
            return false;
      }
      return true;
   }

   private static boolean isWaterPatch(BlockPos corner, Set<BlockPos> deepSurface) {
      for (int x = 0; x < WATER_PATCH_SIZE; x++) {
         for (int z = 0; z < WATER_PATCH_SIZE; z++) {
            if (!deepSurface.contains(corner.offset(x, 0, z)))
               return false;
         }
      }
      return true;
   }

   private static BoundingBox createBoundsFromPosToWaterPatch(BlockPos origin, BlockPos patch) {
      BoundingBox bounds =
            BoundingBox.fromCorners(
                  patch.above(SPACE_ABOVE_WATER),
                  patch.offset(WATER_PATCH_SIZE - 1, 1 - WATER_PATCH_DEPTH, WATER_PATCH_SIZE - 1));
      // the origin position is the space in front of the block that was clicked, so the block is usually below it
      return bounds.encapsulate(origin).encapsulate(origin.below());
   }

   private static void addWaterUpToPatch(Room water, BlockPos patch, Set<BlockPos> surface) {
      BoundingBox bounds = createBoundsFromPosToWaterPatch(water.origin(), patch);
      water.passableBlocks().add(new BlockPos(bounds.minX(), bounds.minY(), bounds.minZ()));
      water.passableBlocks().add(new BlockPos(bounds.maxX(), bounds.maxY(), bounds.maxZ()));

      for (BlockPos pos : surface) {
         if (!bounds.isInside(pos))
            continue;
         water.passableBlocks().add(pos);
         // surface water blocks are the actual blocks that are counted as 'valid'
         water.validFloorBlocks().add(pos);
      }
   }

   private static Optional<BlockPos> findClosestSurface(BlockPos start, Level level) {
      BlockPos pos = start;
      while (isWater(level, pos) && isWater(level, pos.above()))
         // player might have clicked a block deep underwater - we need to find its surface
         pos = pos.above();
      if (isWaterSurface(level, pos))
         return Optional.of(pos.immutable());

      // goes through the closest positions first
      for (BlockPos nearby : BlockPos
            .withinBoxByManhattanDistance(start, WATER_SEARCH_DISTANCE, WATER_SEARCH_DISTANCE, WATER_SEARCH_DISTANCE)) {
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
