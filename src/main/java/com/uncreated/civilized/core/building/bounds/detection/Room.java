package com.uncreated.civilized.core.building.bounds.detection;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.Nullable;

import org.joml.Vector2i;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

@Getter
@Setter
@Accessors(fluent = true)
public final class Room {
   private final BlockPos origin;
   private boolean enclosed;
   private boolean originObstructed;
   private boolean tooLarge;
   private boolean tooSmall;
   private Set<BlockPos> passableBlocks;
   private Set<RoomDoor> doors;
   private Set<BlockPos> validFloorBlocks;
   private Set<BlockPos> solidBlocks;
   private Set<Vector2i> roofedBlocks;
   /** The first block that leads outside if the room is not enclosed. */
   @Setter(AccessLevel.NONE)
   private @Nullable BlockPos leak;
   private AABB bounds;

   public Room(BlockPos origin) {
      this.origin = origin;
      this.enclosed = true;
      this.originObstructed = false;
      this.tooLarge = false;
      this.tooSmall = false;
      this.passableBlocks = new LinkedHashSet<>();
      this.doors = new LinkedHashSet<>();
      this.validFloorBlocks = new LinkedHashSet<>();
      this.solidBlocks = new LinkedHashSet<>();
      this.roofedBlocks = new LinkedHashSet<>();
      this.bounds = createBounds(solidBlocks);
   }

   public void markLeak(BlockPos outsidePos) {
      enclosed = false;
      if (leak == null)
         leak = outsidePos.immutable();
   }

   void detectFloorBlocks(Level level) {
      Set<BlockPos> passable = new HashSet<>(passableBlocks);
      for (BlockPos pos : passableBlocks) {
         boolean somethingToStandOn = !passable.contains(pos.below());
         boolean headroom = passable.contains(pos.above());
         if (somethingToStandOn && headroom && level.getFluidState(pos).isEmpty())
            validFloorBlocks.add(pos);
      }
   }

   private AABB createBounds(Set<BlockPos> solidBlocks) {
      int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
      int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
      for (BlockPos pos : solidBlocks) {
         minX = Math.min(minX, pos.getX());
         minY = Math.min(minY, pos.getY());
         minZ = Math.min(minZ, pos.getZ());
         maxX = Math.max(maxX, pos.getX());
         maxY = Math.max(maxY, pos.getY());
         maxZ = Math.max(maxZ, pos.getZ());
      }

      return AABB.encapsulatingFullBlocks(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
   }

   @Override
   public String toString() {
      return String.format(
            "Room[passableBlocks: %s doors: %s enclosed: %s originObstructed: %s, tooLarge: %s]",
            passableBlocks.size(),
            doors.size(),
            enclosed,
            originObstructed,
            tooLarge);
   }
}
