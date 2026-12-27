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
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class CropFarmPlotUtil {

   private CropFarmPlotUtil() {
   }

   /**
    * @return a list of farmland blocks within the bounds of the specified building, ordered by the ones closest to its
    *         center.
    */
   public static List<BlockPos> findPlots(Building cropFarm, Level level) {
      return findBlocks(cropFarm, level, pos -> level.getBlockState(pos).getBlock() instanceof FarmlandBlock);
   }

   /**
    * @return a deterministic list of farmland blocks (ordered by position from the cropFarm's center) that a farmer is
    *         allowed to tend to.
    */
   public static List<BlockPos> findTendedPlots(Building cropFarm, Level level, int maxPlots) {
      List<BlockPos> plots = findPlots(cropFarm, level);
      return plots.subList(0, Math.min(maxPlots, plots.size()));
   }

   /**
    * @return the blocks a farmer should till to end up with {@code maxPlots} plots, closest to the cropFarm's center
    *         first. Empty when there are already enough. Ground that's too far from water is left out, since it would
    *         dry out and turn back into dirt.
    */
   public static List<BlockPos> findTillableBlocks(Building cropFarm, Level level, int maxPlots) {
      int plotsNeeded = maxPlots - findPlots(cropFarm, level).size();
      List<BlockPos> tillable = new ArrayList<>();
      if (plotsNeeded <= 0)
         return tillable;

      for (BlockPos pos : findBlocks(cropFarm, level, pos -> canTill(level, pos))) {
         if (tillable.size() >= plotsNeeded)
            break;

         if (FarmlandBlockInvoker.civilized$isNearWater(level, pos))
            tillable.add(pos);
      }
      return tillable;
   }

   private static boolean canTill(Level level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      // hoes work on paths too, but the player will have put those there on purpose
      if (!state.is(BlockTags.TURNS_INTO_FARMLAND) || state.is(Blocks.DIRT_PATH))
         return false;

      // needs open sky so that farmers don't till cave floors underneath the field
      BlockPos above = pos.above();
      return level.getBlockState(above).isAir() && level.canSeeSky(above);
   }

   private static List<BlockPos> findBlocks(Building cropFarm, Level level, Predicate<BlockPos> filter) {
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
