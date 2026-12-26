package com.uncreated.civilized.core.building.production.bills;

import java.util.Optional;
import java.util.function.BiPredicate;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * Represents a single part of a recipe. For example, crafting recipes have only one recipe slot, whereas item cooking
 * have two: one for the cooking ingredient, and one for burnable fuel.
 * 
 * @param translationKey
 *           the translation of what one would commonly refer to this slot as, e.g. "Crafting", "Fuel"
 * @param isItemAllowed
 *           whether the specified item is allowed in this recipe slot.
 */
public record RecipeSlotType(String translationKey, BiPredicate<ItemStack, Level> isItemAllowed) {

   public static final RecipeSlotType INGREDIENTS =
         new RecipeSlotType("production_bill.recipe_slot.ingredients", (stack, level) -> true);

   public static RecipeSlotType fuel() {
      return new RecipeSlotType(
            "production_bill.recipe_slot.fuel",
            (stack, level) -> stack.has(DataComponents.COOKING_FUEL));
   }

   /**
    * @returns how many ticks the item burns for in a normal furnace, or 0 if it isn't a fuel.
    */
   public static int getBurnTime(ItemStack fuel, ServerLevel level) {
      // the burn time only depends on the furnace if we say which one it is, and we don't. The reason why we're able to
      // do this is because other vanilla furnaces (e.g. blast furnaces and smokers) use fuel twice as fast but also
      // cook twice as fast, so a piece of fuel cooks the same number of items in all of them.
      LootContext context =
            new LootContext.Builder(new LootParams.Builder(level).create(LootContextParamSets.EMPTY))
                  .create(Optional.empty());
      return ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
   }

   public MutableComponent name() {
      return Component.translatable(translationKey);
   }

   public boolean isItemAllowed(ItemStack stack, Level level) {
      return isItemAllowed.test(stack, level);
   }
}
