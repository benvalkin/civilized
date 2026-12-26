package com.uncreated.civilized.core.building.bounds;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

import org.jetbrains.annotations.NotNull;

import com.uncreated.civilized.core.building.bounds.detection.BoundsDetectionResult;
import com.uncreated.civilized.core.building.bounds.detection.BoundsDetector;
import com.uncreated.civilized.core.building.bounds.detection.Room;

import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Getter
public class BuildingBounds {

   private final Random random = new Random();

   public static BuildingBounds decode(FriendlyByteBuf buffer) {
      return new BuildingBounds(buffer.readBlockPos(), buffer.readBlockPos(), buffer.readBlockPos());
   }

   public void encode(FriendlyByteBuf buffer) {
      buffer.writeBlockPos(center);
      buffer.writeBlockPos(lowerCorner);
      buffer.writeBlockPos(upperCorner);
   }

   private final BlockPos center;
   private final BlockPos lowerCorner;
   private final BlockPos upperCorner;
   private final AABB encapsulatingAABB;

   public BuildingBounds(BlockPos center, BlockPos lowerCorner, BlockPos upperCorner) {
      this.center = center;
      this.lowerCorner = lowerCorner;
      this.upperCorner = upperCorner;
      encapsulatingAABB = AABB.encapsulatingFullBlocks(lowerCorner, upperCorner);
   }

   public static BuildingBounds singleBlock(BlockPos center) {
      return new BuildingBounds(center, center, center);
   }

   public boolean contains(BlockPos pos) {
      return encapsulatingAABB.contains(Vec3.atCenterOf(pos));
   }

   /**
    * How far away a building's sign can be from its bounds. Detected bounds stop at the building's walls which would
    * otherwise leave out signs placed outside the building.
    */
   public static final int SIGN_MARGIN = 1;

   public boolean isInSignArea(BlockPos pos) {
      return encapsulatingAABB.inflate(SIGN_MARGIN, 0, SIGN_MARGIN).contains(Vec3.atCenterOf(pos));
   }

   /** Signs are allowed to be in this area which is a little horizontally bigger than the actual building bounds. */
   public BuildingBounds signArea() {
      return new BuildingBounds(
            center,
            lowerCorner.offset(-SIGN_MARGIN, 0, -SIGN_MARGIN),
            upperCorner.offset(SIGN_MARGIN, 0, SIGN_MARGIN));
   }

   /**
    * @returns {@code true} if this @{@link BuildingBounds} significantly overlaps with the specified
    *          other @{@link BuildingBounds}. Building bounds are allowed to overlap by 1 block to allow for two
    *          buildings or pens to have shared walls. So, if the two buildings overlap but by only 1 block,
    *          {@code true} will still be returned}.
    */
   public boolean isOverlapping(BuildingBounds other) {
      // shrinking both by half a block removes 1 block from the actual intersected bounds
      return encapsulatingAABB.deflate(0.5).intersects(other.getEncapsulatingAABB().deflate(0.5));
   }

   /**
    * The same as {@link #getEncapsulatingAABB()}, but deflated by 0.5 blocks. Useful for bounds checks when a
    * neighboring building may have a shared wall (i.e. it's actual bounds overlap by 1 block).
    */
   public AABB getInteriorAABB() {
      return encapsulatingAABB.deflate(0.5, 0, 0.5);
   }

   public int getDirectionBound(Direction direction) {
      return switch (direction) {
      case EAST -> upperCorner.getX();
      case WEST -> lowerCorner.getX();
      case SOUTH -> upperCorner.getZ();
      case NORTH -> lowerCorner.getZ();
      case UP -> upperCorner.getY();
      case DOWN -> lowerCorner.getY();
      };
   }

   public void traverseBlocksWithin(Consumer<BoundsTraversal> action) {
      BlockPos.MutableBlockPos current = lowerCorner.mutable();

      BoundsTraversal traversal = new BoundsTraversal(current);

      for (int x = lowerCorner.getX(); x <= upperCorner.getX(); x++) {
         for (int z = lowerCorner.getZ(); z <= upperCorner.getZ(); z++) {

            traversal.resetSkipToNextXZ();

            for (int y = lowerCorner.getY(); y <= upperCorner.getY(); y++) {
               traversal.setCurrentBlockPos(current.set(x, y, z));

               action.accept(traversal);

               if (traversal.shouldTerminate())
                  return;

               if (traversal.shouldSkipToNextXZ())
                  break;
            }
         }
      }
   }

   public void traverseBlocksWithinTerminateYChecksIfCanSeeSky(Consumer<BlockPos.MutableBlockPos> action, Level level) {
      BlockPos.MutableBlockPos current = lowerCorner.mutable();

      for (int x = lowerCorner.getX(); x <= upperCorner.getX(); x++) {
         for (int z = lowerCorner.getZ(); z <= upperCorner.getZ(); z++) {
            for (int y = lowerCorner.getY(); y <= upperCorner.getY(); y++) {
               action.accept(current.set(x, y, z));

               if (level.canSeeSky(current))
                  break;
            }
         }
      }
   }

   public void traverseBaseRectangleBlocks(Consumer<BlockPos> action, int y) {
      BlockPos.MutableBlockPos current = lowerCorner.mutable();
      for (int x = lowerCorner.getX(); x <= upperCorner.getY(); x++) {
         for (int z = lowerCorner.getZ(); z <= upperCorner.getZ(); z++) {
            action.accept(current.set(x, y, z));
         }
      }
   }

   /**
    * @returns a set of floor block positions inside any of the building's detected rooms. Floor positions must be fully
    *          enclosed by valid rooms in order to be included in the result set. If none of the rooms are enclosed
    *          anymore (e.g. a wall was knocked out) the main room's floor is used instead.
    */
   public Set<BlockPos> findValidInsideFloorBlocks(Level level) {
      BoundsDetectionResult rooms = new BoundsDetector().detect(center, level);
      Set<BlockPos> floor = new HashSet<>();
      for (Room room : rooms.enclosedRooms())
         addFloorWithinBounds(room, floor);

      if (floor.isEmpty())
         addFloorWithinBounds(rooms.mainRoom(), floor);
      return floor;
   }

   private void addFloorWithinBounds(Room room, Set<BlockPos> floor) {
      for (BlockPos pos : room.validFloorBlocks()) {
         // a door can lead into a room of a neighbouring building, and an unenclosed room can lead anywhere
         if (contains(pos))
            floor.add(pos);
      }
   }

   public BlockPos findRandomInsideFloorBlock(Level level) {
      List<BlockPos> floorBlocks = findValidInsideFloorBlocks(level).stream().toList();
      if (floorBlocks.isEmpty())
         return center;

      int randomIndex = random.nextInt(floorBlocks.size());
      return floorBlocks.get(randomIndex);
   }

   public Optional<BlockPos> findRandomStandableSpot(Level level, RandomSource random, int attempts) {
      for (int attempt = 0; attempt < attempts; attempt++) {
         int x = random.nextIntBetweenInclusive(lowerCorner.getX(), upperCorner.getX());
         int z = random.nextIntBetweenInclusive(lowerCorner.getZ(), upperCorner.getZ());

         // avoid loading chunks that are not loaded
         if (!level.hasChunkAt(new BlockPos(x, lowerCorner.getY(), z)))
            continue;

         for (int y = lowerCorner.getY(); y <= upperCorner.getY(); y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (isStandable(level, pos))
               return Optional.of(pos);
         }
      }

      return Optional.empty();
   }

   private static boolean isStandable(Level level, BlockPos pos) {
      return blockIsAirAboveFloor(pos, level) && level.getBlockState(pos.above()).isAir()
            && level.getFluidState(pos.below()).isEmpty();
   }

   public static boolean blockIsAirAboveFloor(BlockPos pos, Level level) {

      if (!level.getBlockState(pos).isAir())
         return false;

      BlockPos.MutableBlockPos below = pos.mutable().move(Direction.DOWN, 1);
      return !level.getBlockState(below).isAir();
   }

   public List<BlockEntity> getBlockEntitiesInsideBuilding(@NotNull Level level, boolean checkUnloadedChunks) {

      List<BlockEntity> blockEntities = new LinkedList<>();

      int lowestChunkX = SectionPos.blockToSectionCoord(lowerCorner.getX());
      int highestChunkX = SectionPos.blockToSectionCoord(upperCorner.getX());
      int lowestChunkZ = SectionPos.blockToSectionCoord(lowerCorner.getZ());
      int highestChunkZ = SectionPos.blockToSectionCoord(upperCorner.getZ());

      for (int chunkX = lowestChunkX; chunkX <= highestChunkX; chunkX++) {
         for (int chunkZ = lowestChunkZ; chunkZ <= highestChunkZ; chunkZ++) {

            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            if (chunk == null) { // chunk is not loaded
               if (!checkUnloadedChunks)
                  continue;

               // load the chunk
               chunk = level.getChunk(chunkX, chunkZ);
            }

            for (Map.Entry<BlockPos, BlockEntity> blockEntity : chunk.getBlockEntities().entrySet()) {
               if (contains(blockEntity.getKey()))
                  blockEntities.add(blockEntity.getValue());
            }
         }
      }

      return blockEntities;
   }

   @Override
   public String toString() {
      return String.format("Center: %s LowerCorner: %s UpperCorner: %s", center, lowerCorner, upperCorner);
   }
}
