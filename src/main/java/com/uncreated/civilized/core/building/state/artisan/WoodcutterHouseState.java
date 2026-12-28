package com.uncreated.civilized.core.building.state.artisan;

import java.util.List;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.production.bills.ItemFilter;
import com.uncreated.civilized.core.building.production.bills.ItemFilterMode;
import com.uncreated.civilized.core.building.production.bills.ItemFilters;
import com.uncreated.civilized.core.building.production.bills.ProductionBill;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.production.bills.ProductionTypes;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeInput;

public class WoodcutterHouseState extends ArtisanHouseState {
   public WoodcutterHouseState(Building building) {
      super(building);
   }

   @Override
   protected List<ProductionType> getSupportedProductionTypes() {
      return List.of(ProductionTypes.SMELTING);
   }

   @Override
   protected List<ProductionBill> getDefaultProductionBills(ProductionType productionType) {
      if (productionType.is(ProductionTypes.SMELTING))
         return List.of(
               createDefaultBill(
                     "minecraft:charcoal",
                     ProductionTypes.SMELTING,
                     List.of(new ItemStack(Items.OAK_LOG)),
                     new ItemFilters(ItemFilter.allowAllItems(), charcoalFuel()),
                     new ItemStack(Items.CHARCOAL)));
      return List.of();
   }

   private static ItemFilter charcoalFuel() {
      return new ItemFilter(
            ItemFilterMode.WHITELIST,
            List.of(
                  new ItemStack(Items.CHARCOAL),
                  new ItemStack(Items.COAL),
                  new ItemStack(Items.OAK_LOG),
                  new ItemStack(Items.SPRUCE_LOG),
                  new ItemStack(Items.BIRCH_LOG),
                  new ItemStack(Items.JUNGLE_LOG),
                  new ItemStack(Items.ACACIA_LOG),
                  new ItemStack(Items.DARK_OAK_LOG)));
   }

   private static final List<Item> ALLOWED_OUTPUT_ITEMS = List.of(Items.CHARCOAL);

   @Override
   public boolean recipeAllowed(
         ProductionType productionType,
         RecipeInput recipeInput,
         ItemStack resultItem,
         ServerLevel level) {
      return itemIsOneOf(resultItem, ALLOWED_OUTPUT_ITEMS);
   }

   @Override
   public Component getAllowedRecipeHelp() {
      return Component.translatable(
            "menu.building.residence.production_bills.edit_recipe.tooltip.allowed_recipe_help.woodcutter");
   }
}
