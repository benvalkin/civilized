package com.uncreated.civilized.core.building.entity.behaviour.church;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.uncreated.civilized.core.building.bounds.BuildingBounds;
import net.minecraft.util.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Where everyone stands in a church: the priest at the lectern, and the congregation facing them.
 *
 * @param seats
 *           everywhere that has a clear view of the priest, best ones first
 */
public record ChurchSeating(BlockPos priestSpot, List<BlockPos> seats) {

   private static final int MIN_DISTANCE_FROM_PRIEST = 3;
   private static final double EYE_HEIGHT = 1.6;

   /**
    * @return a complete {@link ChurchSeating} containing valid church seating spots, or empty if i) the church has no
    *         lectern that a priest can stand at or ii) if no seats can be found.
    */
   public static Optional<ChurchSeating> findCongregationSeating(BuildingBounds church, Level level) {
      List<BlockEntity> lecterns = new LinkedList<>();
      for (BlockEntity blockEntity : church.getBlockEntitiesInsideBuilding(level, false)) {
         if (blockEntity instanceof LecternBlockEntity lecternBlockEntity) {
            lecterns.add(lecternBlockEntity); // could be multiple lecterns that we can potentially use
         }
      }

      if (lecterns.isEmpty())
         return Optional.empty();

      Set<BlockPos> floor = church.findValidInsideFloorBlocks(level);
      // nobody should have to stand on a bed or a chest
      floor.removeIf(pos -> isOnFurniture(pos, level));

      for (BlockEntity lecternBlockEntity : lecterns) {
         BlockPos lectern = lecternBlockEntity.getBlockPos();
         Optional<BlockPos> priestSpot =
               findSpotForPriest(lectern, lecternBlockEntity.getBlockState().getValue(LecternBlock.FACING), floor);
         if (priestSpot.isPresent()) {
            List<BlockPos> seats = findSeats(lectern, priestSpot.get(), floor, level);

            if (seats.isEmpty())
               return Optional.empty();

            return Optional.of(new ChurchSeating(priestSpot.get(), seats));
         }
      }

      return Optional.empty();
   }

   /**
    * @return a random place in the church for the priest and one other villager to stand and talk, facing each other with
    *         one clear block in between. Empty if there isn't enough open floor.
    */
   public static Optional<ChurchSeating> findConversationSpots(BuildingBounds church, Level level) {
      Set<BlockPos> floor = church.findValidInsideFloorBlocks(level);
      floor.removeIf(pos -> isOnFurniture(pos, level));

      for (BlockPos priestSpot : Util.toShuffledList(floor.stream(), level.getRandom())) {
         for (Direction direction : Direction.Plane.HORIZONTAL.shuffledCopy(level.getRandom())) {
            BlockPos otherSpot = priestSpot.relative(direction, 2);
            if (floor.contains(priestSpot.relative(direction)) && floor.contains(otherSpot))
               return Optional.of(new ChurchSeating(priestSpot, List.of(otherSpot)));
         }
      }
      return Optional.empty();
   }

   private static boolean isOnFurniture(BlockPos pos, Level level) {
      BlockState below = level.getBlockState(pos.below());
      return below.is(BlockTags.BEDS) || below.hasBlockEntity();
   }

   private static Optional<BlockPos> findSpotForPriest(BlockPos lectern, Direction readingSide, Set<BlockPos> floor) {
      List<Direction> sides =
            List.of(
                  readingSide,
                  readingSide.getClockWise(),
                  readingSide.getCounterClockWise(),
                  readingSide.getOpposite());
      for (Direction side : sides) {
         BlockPos spot = lectern.relative(side);
         if (floor.contains(spot))
            return Optional.of(spot);
         // the lectern may be raised up on a block
         if (floor.contains(spot.below()))
            return Optional.of(spot.below());
      }
      return Optional.empty();
   }

   private static List<BlockPos> findSeats(BlockPos lectern, BlockPos priestSpot, Set<BlockPos> floor, Level level) {
      List<BlockPos> seats = new ArrayList<>();
      for (BlockPos pos : floor) {
         boolean notTooCloseToPriest = pos.distSqr(priestSpot) >= MIN_DISTANCE_FROM_PRIEST * MIN_DISTANCE_FROM_PRIEST;
         if (notTooCloseToPriest && !isLoneBlock(pos, floor) && hasClearView(pos, priestSpot, level)) {
            seats.add(pos);
         }
      }

      seats.sort(
            // in front of priest first (Java sorts 'false' before 'true'
            Comparator.comparing((BlockPos pos) -> !isInFrontOfPriest(pos, lectern, priestSpot))
                  // 'even' coordinate seats first (to achieve gaps in between)
                  .thenComparing(pos -> Math.floorMod(pos.getX() + pos.getZ(), 2))
                  // seats closest to the priest first
                  .thenComparingDouble(pos -> pos.distSqr(priestSpot)));
      return seats;
   }

   /** @return whether the spot isn't level with any of the floor around it because the block is raised by one block. */
   private static boolean isLoneBlock(BlockPos standableBlock, Set<BlockPos> floor) {
      for (Direction direction : Direction.Plane.HORIZONTAL) {
         // if we can find at least one floor block that is level with this block, it does not count as a lone raised
         // block.
         if (floor.contains(standableBlock.relative(direction)))
            return false;
      }
      return true;
   }

   private static boolean isInFrontOfPriest(BlockPos pos, BlockPos lectern, BlockPos priestSpot) {
      Vec3i facing = lectern.subtract(priestSpot);
      Vec3i toSeat = pos.subtract(priestSpot);
      return facing.getX() * toSeat.getX() + facing.getZ() * toSeat.getZ() > 0;
   }

   private static boolean hasClearView(BlockPos seat, BlockPos priestSpot, Level level) {
      Vec3 from = Vec3.atBottomCenterOf(seat).add(0, EYE_HEIGHT, 0);
      Vec3 to = Vec3.atBottomCenterOf(priestSpot).add(0, EYE_HEIGHT, 0);
      ClipContext sightLine =
            new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty());
      return level.clip(sightLine).getType() == HitResult.Type.MISS;
   }
}
