package com.uncreated.civilized.core.beauty;

import net.minecraft.world.level.block.Block;

public record Contribution(Block block, int count, BeautyValue beautyValue) {

   public float total() {
      return Math.clamp(count * beautyValue.value(), -beautyValue.maxContribution(), beautyValue.maxContribution());
   }

   public boolean isCapped() {
      return Math.abs(count * beautyValue.value()) > beautyValue.maxContribution();
   }
}
