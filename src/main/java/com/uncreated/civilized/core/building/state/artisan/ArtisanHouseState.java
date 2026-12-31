package com.uncreated.civilized.core.building.state.artisan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.production.RecipeProductionMachine;
import com.uncreated.civilized.core.building.production.bills.ItemFilters;
import com.uncreated.civilized.core.building.production.bills.NbtHelper;
import com.uncreated.civilized.core.building.production.bills.ProductionBill;
import com.uncreated.civilized.core.building.production.bills.ProductionRecipe;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.production.bills.ProductionTypes;
import com.uncreated.civilized.core.building.production.bills.RecipeAllowed;
import com.uncreated.civilized.core.building.production.bills.strategy.ProductionStrategyType;
import com.uncreated.civilized.core.building.production.orders.ProductionOrder;
import com.uncreated.civilized.core.building.state.BuildingState;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerStore;
import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;

public abstract class ArtisanHouseState extends BuildingState {

   private final Map<ProductionType, List<ProductionBill>> productionLines;

   public ArtisanHouseState(Building building) {
      super(building);

      productionLines = new HashMap<>();
      for (ProductionType productionType : getSupportedProductionTypes())
         productionLines.put(productionType, new ArrayList<>());

      assert !getSupportedProductionTypes().isEmpty() : "House must support at least one ProductionType.";
   }

   public <Order extends ProductionOrder> void createProductionOrders(
         RecipeProductionMachine<Order> machine,
         ServerLevel serverLevel) {

      machine.clearOrders();

      RecipeManager recipeManager = serverLevel.getServer().getRecipeManager();

      List<ProductionBill> productionBills =
            this.productionLines.getOrDefault(machine.getProductionType(), new ArrayList<>());

      int maxWorkedBills = getMaxWorkedBills(ServerVillagerStore.INSTANCE);

      if (maxWorkedBills == 0)
         return;

      int workedBills = 0;

      for (int i = 0; i < productionBills.size(); i++) {

         String key = "productionBill_" + i;
         try {
            ProductionBill bill = productionBills.get(i);

            if (!bill.isEnabled())
               continue;

            workedBills++;

            Optional<RecipeHolder<?>> recipe = bill.resolveRecipe(recipeManager);

            if (recipe.isEmpty())
               continue;

            Order order = machine.createOrderFromBill(key, bill, serverLevel);
            machine.registerOrder(order);

            if (workedBills >= maxWorkedBills)
               break; // worker does not have enough skill to work on any more bill

         } catch (Exception e) {
            LogUtils.getLogger()
                  .error(
                        "Could not create production order for {} production bill: {}",
                        this.building.getBuildingType(),
                        key,
                        e);
         }
      }
   }

   public void applyNbt(CompoundTag compoundTag, HolderLookup.Provider registryAccess) {
      for (ProductionType productionType : getSupportedProductionTypes()) {
         readProductionLine(compoundTag, registryAccess, productionType);
      }
   }

   private void readProductionLine(
         CompoundTag compoundTag,
         HolderLookup.Provider registryAccess,
         ProductionType productionType) {

      if (!getSupportedProductionTypes().contains(productionType))
         return;

      String key = "production_bills_" + productionType.name().toLowerCase();
      if (!compoundTag.contains(key))
         return;

      CompoundTag billsTag = compoundTag.getCompoundOrEmpty(key);
      List<ProductionBill> productionBills = new ArrayList<>();
      ListTag list = billsTag.getListOrEmpty("production_bills");
      for (Tag tag : list) {
         if (!(tag instanceof CompoundTag bt))
            continue;

         Identifier productionTypeResourceId =
               Identifier.parse(bt.getStringOr("production_type", productionType.resourceLocation().toString()));

         ProductionBill bill =
               new ProductionBill(
                     bt.getStringOr("recipe_name", ""),
                     ProductionTypes.getFromResourceLocation(productionTypeResourceId),
                     ProductionStrategyType.valueOf(
                           bt.getStringOr("production_strategy_type", ProductionStrategyType.PRODUCE_UP_TO.name())),
                     bt.getIntOr("bill_amount", 1),
                     bt.getBooleanOr("enabled", false),
                     NbtHelper.readItemList(bt.getListOrEmpty("input_items"), registryAccess),
                     readIngredientFilters(bt, registryAccess, productionType),
                     NbtHelper.readItem(bt.getCompoundOrEmpty("display_item"), registryAccess));
         productionBills.add(bill);
      }

      productionLines.put(productionType, productionBills);
   }

   private static ItemFilters readIngredientFilters(
         CompoundTag billTag,
         HolderLookup.Provider registryAccess,
         ProductionType productionType) {

      ItemFilters filters = ItemFilters.fromNbt(billTag.getListOrEmpty("ingredient_filters"), registryAccess);

      // failsafe for in case the saved production bill's number of filters doesn't match the recipe's number of input
      // slots - we simply create default filters when this happens.
      return filters.size() == productionType.recipeSlots().size() ? filters
            : productionType.createDefaultItemFilters().get();
   }

   public CompoundTag toNbt(HolderLookup.Provider registryAccess) {
      CompoundTag tag = new CompoundTag();

      for (ProductionType productionType : productionLines.keySet()) {
         writeProductionBills(registryAccess, tag, productionType);
      }

      return tag;
   }

   private void writeProductionBills(
         HolderLookup.Provider registryAccess,
         CompoundTag rootTag,
         ProductionType productionType) {
      CompoundTag tag = new CompoundTag();
      ListTag list = new ListTag();

      List<ProductionBill> productionBills = this.productionLines.get(productionType);
      for (ProductionBill bill : productionBills) {
         CompoundTag billTag = new CompoundTag();
         billTag.putString("recipe_name", bill.getMinecraftRecipeName());
         billTag.putString("production_type", bill.getProductionType().resourceLocation().toString());
         billTag.putString("production_strategy_type", bill.getProductionStrategy().getType().name());
         billTag.putInt("bill_amount", bill.getBillAmount());
         billTag.putBoolean("enabled", bill.isEnabled());
         billTag.put("input_items", NbtHelper.writeItemList(bill.getInputItems(), registryAccess));
         billTag.put("ingredient_filters", bill.getItemFilters().toNbt(registryAccess));
         billTag.put("display_item", NbtHelper.writeItem(bill.getDisplayItem(), registryAccess));
         list.add(billTag);
      }

      tag.put("production_bills", list);
      rootTag.put("production_bills_" + productionType.name().toLowerCase(), tag);
   }

   public Optional<List<ProductionBill>> tryGetProductionBills(ProductionType productionType) {
      return Optional.ofNullable(productionLines.get(productionType));
   }

   public List<ProductionBill> getProductionBills(ProductionType productionType) {
      return tryGetProductionBills(productionType).orElseThrow(
            () -> new UnsupportedOperationException(
                  "Artisan building does not support production type: " + productionType));
   }

   public int getMaxWorkedBills(VillagerStore store) {
      int maxWorkedBills = 0;
      for (VillagerInfo worker : BuildingUtil.getWorkers(building, store)) {
         VillagerSkill skill = worker.getOccupation().relevantSkill();
         int level = skill == null ? 0 : worker.getSkills().getLevel(skill);
         maxWorkedBills = Math.max(maxWorkedBills, SkillEffects.getMaxAllowedProductionBills(level));
      }
      return maxWorkedBills;
   }

   public void addBill(ProductionBill productionBill) {
      productionLines.computeIfPresent(productionBill.getProductionType(), (type, bills) -> {
         bills.add(productionBill);
         return bills;
      });
   }

   public void removeBill(ProductionType productionType, int index) {
      productionLines.computeIfPresent(productionType, (type, bills) -> {
         bills.remove(index);
         return bills;
      });
   }

   public void replaceBill(int index, ProductionBill productionBill) {
      productionLines.computeIfPresent(productionBill.getProductionType(), (type, bills) -> {
         bills.set(index, productionBill);
         return bills;
      });

   }

   protected abstract List<ProductionType> getSupportedProductionTypes();

   protected abstract List<ProductionBill> getDefaultProductionBills(ProductionType productionType);

   public boolean tryLoadDefaultProductionBills() {

      boolean result = false;
      for (Map.Entry<ProductionType, List<ProductionBill>> line : productionLines.entrySet()) {
         List<ProductionBill> defaultBills = getDefaultProductionBills(line.getKey());
         if (line.getValue().isEmpty() && !defaultBills.isEmpty()) {
            // we create a wrapping new list because getDefaultProductionBills may return an immutable list (from people
            // calling List.of), and we need to be able to add and remove bills
            line.setValue(new ArrayList<>(defaultBills));
            result = true;
         }
      }

      return result;
   }

   public RecipeEvaluation serverEvaluateRecipe(
         ProductionType productionType,
         List<ItemStack> inputs,
         ServerLevel level) {
      Optional<ProductionRecipe> recipe = productionType.recipeLookup().find(inputs, level);
      if (recipe.isEmpty())
         return new RecipeEvaluation(Optional.empty(), RecipeAllowed.INVALID_RECIPE);

      boolean allowed = recipeAllowed(productionType, recipe.get().input(), recipe.get().result(), level);
      return new RecipeEvaluation(recipe, allowed ? RecipeAllowed.ALLOWED : RecipeAllowed.NOT_ALLOWED);
   }

   public record RecipeEvaluation(Optional<ProductionRecipe> recipe, RecipeAllowed recipeAllowed) {

      public ItemStack resultItem() {
         return recipe.map(ProductionRecipe::result).orElse(ItemStack.EMPTY);
      }
   }

   public abstract boolean recipeAllowed(
         ProductionType productionType,
         RecipeInput recipeInput,
         ItemStack resultItem,
         ServerLevel level);

   public abstract Component getAllowedRecipeHelp();

   protected static boolean recipeHasAtLeastOneIngredientWithMatchingTag(
         RecipeInput recipeInput,
         List<TagKey<Item>> allowedTags) {
      for (int i = 0; i < recipeInput.size(); ++i) {
         ItemStack item = recipeInput.getItem(i);

         if (itemHasMatchingTag(item, allowedTags))
            return true;
      }

      return false;
   }

   protected static boolean recipeHasNoIngredientsWithMatchingTag(
         RecipeInput recipeInput,
         List<TagKey<Item>> allowedTags) {
      for (int i = 0; i < recipeInput.size(); ++i) {
         ItemStack item = recipeInput.getItem(i);

         if (itemHasMatchingTag(item, allowedTags))
            return false;
      }

      return true;
   }

   protected static boolean itemHasMatchingTag(ItemStack item, List<TagKey<Item>> allowedTags) {
      return allowedTags.stream().anyMatch(item::is);
   }

   protected static boolean itemDoesNotHaveMatchingTag(ItemStack item, List<TagKey<Item>> allowedTags) {
      return allowedTags.stream().noneMatch(item::is);
   }

   protected static boolean itemIsOneOf(ItemStack item, List<Item> allowedItems) {
      return allowedItems.stream().anyMatch(item::is);
   }

   protected static boolean recipeHasAtLeastOneIngredientThatIsOneOf(RecipeInput recipeInput, List<Item> allowedItems) {
      for (int i = 0; i < recipeInput.size(); ++i) {
         ItemStack item = recipeInput.getItem(i);

         if (itemIsOneOf(item, allowedItems))
            return true;
      }

      return false;
   }

   protected static ProductionBill createDefaultBill(
         String recipe,
         ProductionType productionType,
         List<ItemStack> inputItems,
         ItemFilters itemFilters,
         ItemStack displayItem) {
      return new ProductionBill(
            recipe,
            productionType,
            ProductionStrategyType.PRODUCE_UP_TO,
            16,
            true,
            inputItems,
            itemFilters,
            displayItem);
   }

   protected static ProductionBill createDefaultBill(
         String recipe,
         ProductionType productionType,
         List<ItemStack> inputItems,
         ItemStack displayItem) {
      return createDefaultBill(
            recipe,
            productionType,
            inputItems,
            productionType.createDefaultIngredientFilters(),
            displayItem);
   }
}
