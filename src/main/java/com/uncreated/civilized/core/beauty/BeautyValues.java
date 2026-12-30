package com.uncreated.civilized.core.beauty;

import com.uncreated.civilized.neoforge.registration.DataMapRegistry;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Looks up how beautiful blocks are. Values come from the {@code civilized:beauty_values} data map, so datapacks can
 * change them.
 * <p>
 * This Neoforge data map here may be swapped out with another backend to support other modloaders in the future.
 */
public class BeautyValues {

   /** @return the block's beauty value, which is negative for ugly blocks and 0 for blocks that don't have one */
   public static BeautyValue getBeautyValue(BlockState blockState) {
      BeautyValue value = blockState.typeHolder().getData(DataMapRegistry.BEAUTY_VALUE);
      return value == null ? BeautyValue.NONE : value;
   }
}
