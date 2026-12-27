package com.uncreated.civilized.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmlandBlock;

/** Gives access to Minecraft's own check for whether farmland would stay wet. */
@Mixin(FarmlandBlock.class)
public interface FarmlandBlockInvoker {

   @Invoker("isNearWater")
   static boolean civilized$isNearWater(LevelReader level, BlockPos pos) {
      throw new AssertionError();
   }
}
