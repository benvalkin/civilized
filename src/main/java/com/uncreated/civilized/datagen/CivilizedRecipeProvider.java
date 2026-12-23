package com.uncreated.civilized.datagen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.neoforge.registration.ItemRegistry;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;

public class CivilizedRecipeProvider extends RecipeProvider {

   private static final Logger LOGGER = LogUtils.getLogger();

   private final Set<BuildingType> deedRecipes = new HashSet<>(); // this set is mostly used for validation

   protected CivilizedRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
      super(registries, output);
   }

   @Override
   protected void buildRecipes() {
      // settlement buildings
      paperDeed(BuildingTypes.TOWN_HALL, item(Items.BELL));
      paperDeed(BuildingTypes.INN, tag(ItemTags.BEDS));
      signDeed(BuildingTypes.TOWN_SQUARE, item(Items.LANTERN));
      paperDeed(BuildingTypes.STOREHOUSE, item(Items.CHEST));
      paperDeed(BuildingTypes.CHURCH, item(Items.LECTERN));
      paperDeed(BuildingTypes.TOWN_HOUSE, tag(ItemTags.WOODEN_DOORS));
      paperDeed(BuildingTypes.TAVERN, item(Items.BARREL));

      // military
      paperDeed(BuildingTypes.GUARD_POST, item(Items.SHIELD));
      paperDeed(BuildingTypes.BARRACKS, item(Items.IRON_HELMET));
      // buildingDeed(BuildingTypes.MILITARY_HOUSE, item(Items.IRON_HELMET));

      // worker houses
      paperDeed(BuildingTypes.FARMER_HOUSE, item(Items.WOODEN_HOE));
      paperDeed(BuildingTypes.WOODCUTTER_HOUSE, item(Items.WOODEN_AXE));
      paperDeed(BuildingTypes.MINER_HOUSE, item(Items.WOODEN_PICKAXE));
      paperDeed(BuildingTypes.STONECUTTER_HOUSE, item(Items.STONECUTTER));
      paperDeed(BuildingTypes.RANCHER_HOUSE, item(Items.LEAD));
      paperDeed(BuildingTypes.FISHERMAN_HOUSE, item(Items.FISHING_ROD));
      paperDeed(BuildingTypes.BEEKEEPER_HOUSE, item(Items.HONEY_BOTTLE));
      paperDeed(BuildingTypes.BAKER_HOUSE, item(Items.BREAD));
      paperDeed(BuildingTypes.BUTCHER_HOUSE, item(Items.SMOKER));
      paperDeed(BuildingTypes.BLACKSMITH_HOUSE, item(Items.IRON_INGOT));
      paperDeed(BuildingTypes.MASON_HOUSE, item(Items.STONE_BRICKS));
      paperDeed(BuildingTypes.CARPENTER_HOUSE, item(Items.CRAFTING_TABLE));
      paperDeed(BuildingTypes.TOOLSMITH_HOUSE, item(Items.IRON_SHOVEL));
      paperDeed(BuildingTypes.WEAPONSMITH_HOUSE, item(Items.IRON_SWORD));
      paperDeed(BuildingTypes.ARMORER_HOUSE, item(Items.IRON_CHESTPLATE));
      paperDeed(BuildingTypes.LEATHERWORKER_HOUSE, item(Items.LEATHER));
      paperDeed(BuildingTypes.WEAVER_HOUSE, item(Items.LOOM));
      paperDeed(BuildingTypes.FLETCHER_HOUSE, item(Items.FLETCHING_TABLE));

      // buildingDeed(BuildingTypes.CARTOGRAPHER_HOUSE, item(Items.CARTOGRAPHY_TABLE));
      // buildingDeed(BuildingTypes.ARTIST_HOUSE, item(Items.PAINTING));

      // worksites
      signDeed(BuildingTypes.CROP_FARM, item(Items.WOODEN_HOE));;
      signDeed(BuildingTypes.COW_FARM, item(Items.WHEAT));
      signDeed(BuildingTypes.SHEEP_FARM, tag(ItemTags.WOOL));
      signDeed(BuildingTypes.PIG_FARM, item(Items.CARROT));
      signDeed(BuildingTypes.CHICKEN_FARM, item(Items.WHEAT_SEEDS));
      signDeed(BuildingTypes.BEE_FARM, item(Items.HONEYCOMB));
      signDeed(BuildingTypes.FISHING_SPOT, tag(ItemTags.FISHES));
      signDeed(BuildingTypes.MINE, item(Items.IRON_ORE));
      signDeed(BuildingTypes.QUARRY, item(Items.COBBLESTONE));
      signDeed(BuildingTypes.GROVE, tag(ItemTags.SAPLINGS));

      checkEveryBuildingHasADeedRecipe();
   }

   /** A ring of 8 paper surrounding a building-representative item. */
   private void paperDeed(BuildingType buildingType, Ingredient centerItem) {
      shaped(RecipeCategory.MISC, deed(buildingType)).pattern("PPP")
            .pattern("PXP")
            .pattern("PPP")
            .define('P', Items.PAPER)
            .define('X', centerItem)
            .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
            .save(output);
   }

   /** Any sign + a building-representative item (shapeless). */
   private void signDeed(BuildingType buildingType, Ingredient worksiteItem) {
      shapeless(RecipeCategory.MISC, deed(buildingType)).requires(tag(ItemTags.SIGNS))
            .requires(worksiteItem)
            .unlockedBy("has_sign", has(ItemTags.SIGNS))
            .save(output);
   }

   private Item deed(BuildingType buildingType) {
      if (!deedRecipes.add(buildingType))
         throw new IllegalStateException(
               "Cannot create more than one building deed recipe for building type: " + buildingType.name());

      return ItemRegistry.BUILDING_DEEDS.get(buildingType).get();
   }

   private void checkEveryBuildingHasADeedRecipe() {
      List<String> missing = new ArrayList<>();
      for (BuildingType buildingType : BuildingTypes.all()) {
         if (!deedRecipes.contains(buildingType))
            missing.add(buildingType.name());
      }

      if (!missing.isEmpty())
         LOGGER.warn("Some buildings have no building deed recipe: {}", missing);
   }

   private static Ingredient item(ItemLike item) {
      return Ingredient.of(item);
   }

   public static class Runner extends RecipeProvider.Runner {

      public Runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries) {
         super(packOutput, registries);
      }

      @Override
      protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
         return new CivilizedRecipeProvider(registries, output);
      }

      @Override
      public String getName() {
         return "Civilized recipes";
      }
   }
}
