package com.uncreated.civilized.core.beauty;

import net.minecraft.world.level.block.Block;

public record Contribution(Block block, int count, float valueEach) {
   public float total() {
      return count * valueEach;
   }
}
