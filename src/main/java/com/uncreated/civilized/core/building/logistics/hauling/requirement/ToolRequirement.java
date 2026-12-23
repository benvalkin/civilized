package com.uncreated.civilized.core.building.logistics.hauling.requirement;

import java.util.Comparator;
import java.util.function.Predicate;

import org.jetbrains.annotations.Nullable;

import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.entity.CivilizedVillager;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class ToolRequirement extends InventoryStockRequirement {
   public ToolRequirement(String key, Predicate<ItemStack> test) {
      this(key, test, null);
   }

   /**
    * @param typicalBlock
    *           an example block used to determine which is the best tool to use if the settlement's storage has
    *           different options (e.g. stone pickaxe vs iron pickaxe). The villager takes whichever tool is fastest on
    *           this block.
    */
   public ToolRequirement(String key, Predicate<ItemStack> test, @Nullable Block typicalBlock) {
      super(key, test, fastestFirst(typicalBlock), 1, 1, CivilizedVillager::getWorkInputInventory);
   }

   private static Comparator<ItemStack> fastestFirst(@Nullable Block typicalBlock) {
      BlockState blockState;
      if (typicalBlock == null)
         blockState = null;
      else
         blockState = typicalBlock.defaultBlockState();

      return Comparator.comparingDouble(tool -> -SkillEffects.getEffectiveToolSpeed(tool, blockState));
   }
}
