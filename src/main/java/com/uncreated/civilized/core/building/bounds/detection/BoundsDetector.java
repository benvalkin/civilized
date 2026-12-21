package com.uncreated.civilized.core.building.bounds.detection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.joml.Vector2i;

import com.uncreated.civilized.util.ConnectedBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BoundsDetector {

   public BoundsDetectionResult detect(BlockPos start, Level level) {

      BlockPos first = start.immutable();

      Deque<Room> rooms = new LinkedList<>();
      Room mainRoom = new Room(first);
      rooms.add(mainRoom);

      Set<BlockPos> visited = new HashSet<>();
      List<Room> finalRooms = new ArrayList<>();

      while (!rooms.isEmpty()) {
         Room room = rooms.poll();

         if (visited.contains(room.origin()))
            continue; // room is already visited. This may happen if one room has two doors that lead to the same room.

         bfsFloodFillDetectRoomFeatures(room, visited, level);

         finalRooms.add(room);

         if (!room.enclosed() || room.tooLarge())
            continue; // don't bother trying to explore adjacent doors for a room that's unenclosed

         for (RoomDoor door : room.doors()) {
            BlockPos newRoomOrigin = door.outside();
            Room newRoom = new Room(newRoomOrigin);
            rooms.add(newRoom);
         }
      }

      return new BoundsDetectionResult(finalRooms, mainRoom);
   }

   private static final double MAX_STEP_OVER_HEIGHT = 0.25;

   protected static boolean isOutside(LevelReader level, BlockPos pos) {
      return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
   }

   protected static boolean isPassable(BlockGetter level, BlockPos pos, BlockState state) {
      if (state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES))
         return false; // doors count as parts of walls.

      if (state.is(BlockTags.CLIMBABLE))
         return true; // ladders and vines can be passed through

      VoxelShape collisionShape = state.getCollisionShape(level, pos);
      if (collisionShape.isEmpty()) // block has no collision
         return true;

      // only very low blocks (e.g. carpets and snow layers) will pass this check. Anything taller, like slabs, stairs,
      // beds and chests, is part of the floor or furniture. Thin but tall blocks (e.g. glass panes, iron bars, fences)
      // are part of the walls
      return collisionShape.max(Direction.Axis.Y) <= MAX_STEP_OVER_HEIGHT;
   }

   protected static boolean aboveAndBelowImpassable(BlockGetter level, BlockPos pos) {
      BlockPos above = pos.above();
      BlockPos below = pos.below();
      return !isPassable(level, above, level.getBlockState(above))
            && !isPassable(level, below, level.getBlockState(below));
   }

   protected static boolean isDoor(BlockState state, boolean includeTrapDoors) {
      return state.is(BlockTags.DOORS) || state.is(BlockTags.FENCE_GATES)
            || (includeTrapDoors && state.is(BlockTags.TRAPDOORS));
   }

   protected static boolean isDoorOrigin(BlockState state, boolean includeTrapDoors) {
      return isDoor(state, includeTrapDoors) && (!state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
            || state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER);
   }

   private static final int ROOM_MAX_VOLUME = 5000;

   protected void bfsFloodFillDetectRoomFeatures(Room room, Set<BlockPos> visited, Level level) {

      BlockPos start = room.origin();

      if (isOutside(level, start)) {
         // room immediately leads outside - don't bother trying to explore it
         room.markLeak(start);
         return;
      }

      if (!isPassable(level, start, level.getBlockState(start))) {
         room.originObstructed(true);
         return;
      }

      Deque<BlockPos> toSearch = new ArrayDeque<>();
      BlockPos first = start.immutable();
      visited.add(first);
      toSearch.add(first);
      room.passableBlocks().add(first);
      room.roofedBlocks().add(new Vector2i(first.getX(), first.getZ()));

      Set<BlockPos> doorPositions = new HashSet<>();

      int explored = 0;
      while (!toSearch.isEmpty() && explored < ROOM_MAX_VOLUME) {
         BlockPos pos = toSearch.poll();
         explored++;

         for (BlockPos neighbour : ConnectedBlocks.neighbours(pos, ConnectedBlocks.Adjacency.FACES)) {
            // search Adjacency.FACES to avoid searching through diagonal walls
            boolean alreadyVisited = !visited.add(neighbour);
            if (alreadyVisited)
               continue;

            if (isOutside(level, neighbour)) {
               // it's better to treat unloaded chunks as "outside" so that we don't have to load them in using
               // getBlockState
               if (!level.isLoaded(neighbour) || (isPassable(level, neighbour, level.getBlockState(neighbour))
                     && !aboveAndBelowImpassable(level, neighbour)))
                  room.markLeak(neighbour);
               continue;
            }

            BlockState blockState = level.getBlockState(neighbour);

            if (isPassable(level, neighbour, blockState) && aboveAndBelowImpassable(level, neighbour))
               continue;

            if (isPassable(level, neighbour, blockState)) {
               room.passableBlocks().add(neighbour);
               room.roofedBlocks().add(new Vector2i(neighbour.getX(), neighbour.getZ()));
               toSearch.add(neighbour);
            } else {
               if (!isDoor(blockState, true))
                  room.solidBlocks().add(neighbour);
               else if (isDoorOrigin(blockState, true))
                  doorPositions.add(neighbour);
            }
         }
      }

      if (!toSearch.isEmpty())
         room.tooLarge(true);

      room.detectFloorBlocks(level);

      // we can only populate RoomDoors at the end because we need to have a complete "visited" set to know
      // which way doors are facing relative to the current room

      detectDoors(room, doorPositions, visited, level);
   }

   protected static void detectDoors(Room room, Set<BlockPos> doorPositions, Set<BlockPos> visited, Level level) {
      for (BlockPos doorPosition : doorPositions) {
         BlockState doorState = level.getBlockState(doorPosition);
         Optional<RoomDoor> roomDoor = RoomDoor.fromDoorPos(doorPosition, doorState, visited);

         if (roomDoor.isEmpty())
            continue; // invalid room door

         // there could be an obstructing block on the other side of this door for some reason (practical case a trap
         // door used as a window shutter), in which case it's best to treat it as not valid
         BlockPos outside = roomDoor.get().outside();
         if (!isOutside(level, outside) && !isPassable(level, outside, level.getBlockState(outside)))
            continue;

         room.doors().add(roomDoor.get());
      }
   }
}
