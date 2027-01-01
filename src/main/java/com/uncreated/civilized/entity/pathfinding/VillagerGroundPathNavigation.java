package com.uncreated.civilized.entity.pathfinding;

import java.util.Set;
import javax.annotation.Nullable;

import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;

/**
 * This class is a simple extension of the vanilla {@link GroundPathNavigation} that uses the custom
 * {@link VillagerWalkNodeEvaluator}.
 */
public class VillagerGroundPathNavigation extends GroundPathNavigation {
   public VillagerGroundPathNavigation(Mob mob, Level level) {
      super(mob, level);
   }

   @Override
   protected @NonNull PathFinder createPathFinder(int p_26453_) {
      this.nodeEvaluator = new VillagerWalkNodeEvaluator();
      return new PathFinder(this.nodeEvaluator, p_26453_);
   }

   /**
    * We need this override because of a problem that villagers pathfinding into buildings were facing, caused by the
    * vanilla implementation of this method. Vanilla swaps a solid target (e.g. a chest) for the first free spot above
    * it. The reach range is then measured from that spot, so somewhere on the other side of a wall can wrongly count as
    * having reached the target.
    */
   @SuppressWarnings("NullableProblems") // Mojang's super method is wrongly missing the @Nullable tag
   @Override
   public @Nullable Path createPath(@NotNull BlockPos pos, int reachRange) {
      if (reachRange > 0 && level.isLoaded(pos) && level.getBlockState(pos).isSolid())
         return createPath(Set.of(pos), reachRange);


      return super.createPath(pos, reachRange);
   }
}
