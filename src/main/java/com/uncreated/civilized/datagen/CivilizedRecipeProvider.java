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
      buildingDeed(BuildingTypes.TOWN_HALL, item(Items.BELL));
      buildingDeed(BuildingTypes.INN, tag(ItemTags.BEDS));
      buildingDeed(BuildingTypes.TOWN_SQUARE, item(Items.LANTERN));
      buildingDeed(BuildingTypes.STOREHOUSE, item(Items.CHEST));
      buildingDeed(BuildingTypes.CHURCH, item(Items.LECTERN));
      buildingDeed(BuildingTypes.TOWN_HOUSE, tag(ItemTags.WOODEN_DOORS));
      buildingDeed(BuildingTypes.TAVERN, item(Items.BARREL));

      // military
      buildingDeed(BuildingTypes.GUARD_POST, item(Items.SHIELD));
      buildingDeed(BuildingTypes.BARRACKS, tag(ItemTags.SWORDS));
//      buildingDeed(BuildingTypes.MILITARY_HOUSE, item(Items.IRON_HELMET));

      // worker houses
      buildingDeed(BuildingTypes.FARMER_HOUSE, tag(ItemTags.HOES));
      buildingDeed(BuildingTypes.WOODCUTTER_HOUSE, tag(ItemTags.AXES));
      buildingDeed(BuildingTypes.MINER_HOUSE, tag(ItemTags.PICKAXES));
      buildingDeed(BuildingTypes.STONECUTTER_HOUSE, item(Items.STONECUTTER));
      buildingDeed(BuildingTypes.RANCHER_HOUSE, item(Items.BEEF));
      buildingDeed(BuildingTypes.FISHERMAN_HOUSE, item(Items.FISHING_ROD));
      buildingDeed(BuildingTypes.BEEKEEPER_HOUSE, item(Items.HONEY_BOTTLE));
      buildingDeed(BuildingTypes.BAKER_HOUSE, item(Items.BREAD));
      buildingDeed(BuildingTypes.BUTCHER_HOUSE, item(Items.SMOKER));
      buildingDeed(BuildingTypes.BLACKSMITH_HOUSE, item(Items.IRON_INGOT));
      buildingDeed(BuildingTypes.MASON_HOUSE, item(Items.STONE_BRICKS));
      buildingDeed(BuildingTypes.CARPENTER_HOUSE, item(Items.CRAFTING_TABLE));
      buildingDeed(BuildingTypes.TOOLSMITH_HOUSE, item(Items.SMITHING_TABLE));
      buildingDeed(BuildingTypes.WEAPONSMITH_HOUSE, item(Items.GRINDSTONE));
      buildingDeed(BuildingTypes.ARMORER_HOUSE, item(Items.BLAST_FURNACE));
      buildingDeed(BuildingTypes.LEATHERWORKER_HOUSE, item(Items.LEATHER));
      buildingDeed(BuildingTypes.WEAVER_HOUSE, item(Items.LOOM));
      buildingDeed(BuildingTypes.FLETCHER_HOUSE, item(Items.FLETCHING_TABLE));

//      buildingDeed(BuildingTypes.CARTOGRAPHER_HOUSE, item(Items.CARTOGRAPHY_TABLE));
//      buildingDeed(BuildingTypes.ARTIST_HOUSE, item(Items.PAINTING));

      // worksites
      worksiteDeed(BuildingTypes.CROP_FARM, tag(ItemTags.HOES));
      worksiteDeed(BuildingTypes.COW_FARM, item(Items.WHEAT));
      worksiteDeed(BuildingTypes.SHEEP_FARM, tag(ItemTags.WOOL));
      worksiteDeed(BuildingTypes.PIG_FARM, item(Items.CARROT));
      worksiteDeed(BuildingTypes.CHICKEN_FARM, item(Items.WHEAT_SEEDS));
      worksiteDeed(BuildingTypes.BEE_FARM, item(Items.BEEHIVE));
      worksiteDeed(BuildingTypes.FISHING_SPOT, item(Items.FISHING_ROD));
      worksiteDeed(BuildingTypes.MINE, tag(ItemTags.PICKAXES));
      worksiteDeed(BuildingTypes.QUARRY, item(Items.COBBLESTONE));
      worksiteDeed(BuildingTypes.GROVE, tag(ItemTags.SAPLINGS));

      checkEveryBuildingHasADeedRecipe();
   }

   /** A ring of 8 paper surrounding a building-representative item. */
   private void buildingDeed(BuildingType buildingType, Ingredient centerItem) {
      shaped(RecipeCategory.MISC, deed(buildingType)).pattern("PPP")
            .pattern("PXP")
            .pattern("PPP")
            .define('P', Items.PAPER)
            .define('X', centerItem)
            .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
            .save(output);
   }

   /** Any sign + a building-representative item (shapeless). */
   private void worksiteDeed(BuildingType buildingType, Ingredient worksiteItem) {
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
