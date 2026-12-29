package com.uncreated.civilized.core.building.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.mixins.FarmlandBlockInvoker;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class CropFarmPlotUtil {

   private CropFarmPlotUtil() {
   }

   private static boolean isTilledPlot(Level level, BlockPos pos) {
      return level.getBlockState(pos).getBlock() instanceof FarmlandBlock;
   }

   private static boolean isCropBlock(Level level, BlockPos pos) {
      return level.getBlockState(pos).getBlock() instanceof CropBlock;
   }

   public static List<BlockPos> findAllAlreadyPlantedPlots(Building cropFarm, Level level) {
      return findBlocksWithinCropFarm(cropFarm, level, b -> isTilledPlot(level, b) && isCropBlock(level, b.above()));
   }

   public static List<BlockPos> findWorkablePlots(Building cropFarm, Level level, int maxPlots) {
      List<BlockPos> viableBlocks =
            findBlocksWithinCropFarm(
                  cropFarm,
                  level,
                  b -> FarmlandBlockInvoker.civilized$isNearWater(level, b)
                        && (isTilledPlot(level, b) || isTillable(level, b)));
      if (viableBlocks.size() <= maxPlots)
         return viableBlocks;

      return viableBlocks.subList(0, maxPlots);
   }

   public static List<BlockPos> findReplantablePlots(Building cropFarm, Level level, int maxPlots) {
      return findWorkablePlots(cropFarm, level, maxPlots).stream().filter(b -> isTilledPlot(level, b)).toList();
   }

   public static List<BlockPos> findTillableBlocks(Building cropFarm, Level level, int maxPlots) {
      return findWorkablePlots(cropFarm, level, maxPlots).stream().filter(b -> isTillable(level, b)).toList();
   }

   private static boolean isTillable(Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!state.is(BlockTags.TURNS_INTO_FARMLAND) || state.is(Blocks.DIRT_PATH) || isTilledPlot(level, pos))
         return false;

      // needs open sky so that farmers don't till cave floors underneath the field
      BlockPos above = pos.above();
      return level.getBlockState(above).isAir() && level.canSeeSky(above);
   }

   private static List<BlockPos> findBlocksWithinCropFarm(Building cropFarm, Level level, Predicate<BlockPos> filter) {
      List<BlockPos> blocks = new ArrayList<>();
      cropFarm.getBounds().traverseBlocksWithinTerminateYChecksIfCanSeeSky(pos -> {
         if (filter.test(pos))
            blocks.add(pos.immutable());
      }, level);

      BlockPos centre = cropFarm.getBounds().getCenter();
      // the list is ordered by position so that plots always occur in the same order each time the list is computed
      // (the farmer needs a deterministic set of plots in order to figure out which ones to replant/not replant
      Comparator<BlockPos> closestFirst = Comparator.comparingDouble(block -> block.distSqr(centre));
      blocks.sort(closestFirst.thenComparing(Comparator.naturalOrder()));
      return blocks;
   }
}
