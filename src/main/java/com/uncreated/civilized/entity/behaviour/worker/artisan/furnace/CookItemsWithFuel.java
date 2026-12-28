package com.uncreated.civilized.entity.behaviour.worker.artisan.furnace;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.entity.behaviour.ArtisanHouseBehaviour;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TransferToBuildingInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.BuildingStockRequirement;
import com.uncreated.civilized.core.building.production.PendingProduction;
import com.uncreated.civilized.core.building.production.PendingProductionOutput;
import com.uncreated.civilized.core.building.production.RecipeProductionSystem;
import com.uncreated.civilized.core.building.production.bills.ItemFilter;
import com.uncreated.civilized.core.building.production.bills.ProductionType;
import com.uncreated.civilized.core.building.production.bills.RecipeSlotType;
import com.uncreated.civilized.core.building.production.lines.singleitem.SingleItemRecipeOrder;
import com.uncreated.civilized.core.building.production.lines.singleitem.cooking.CookingMachine;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationService;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourState;
import com.uncreated.civilized.entity.behaviour.Cooldowns;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

public abstract class CookItemsWithFuel extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   private AbstractFurnaceBlockEntity furnaceBlockEntity;
   private MediumDistanceTravelTask travelHelper;

   private CookingMachine cookingMachine;
   private Notification missingIngredientsNotification;
   private Notification missingfuelNotification;

   public CookItemsWithFuel(BehaviourState state) {
      super(state, true, 60 * 20, 20);
   }

   private enum FurnaceUsageDecision {
      LET_THEM_COOK, EXTRACT_COOKED_GOODS, EXTRACT_EVERYTHING, PLACE_NEW_ITEMS, IMPORT_MISSING_ITEMS
   }

   private FurnaceUsageDecision decision;

   /**
    * A furnace's slots hold up to a stack each.
    */
   private static final int FUEL_SLOT_CAPACITY = 64;
   /**
    * Assumed cooking time per item. This value is only used if the ingredient's recipe can't be found.
    */
   private static final int DEFAULT_COOKING_TIME = 200;
   protected static final int FAST_COOKING_TIME = DEFAULT_COOKING_TIME / 2;

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      if (getBehaviourCooldowns().hasCooldown(Cooldowns.START, level.getGameTime()))
         return false;

      // take care that we use the villager's workBuilding and not their worksite, as their worksite may refer to a
      // standalone Grove/Mine if their occupation supports crafting and cooking items (e.g. woodcutter)
      Building workBuilding = getWorkBuilding().getBuilding();
      if (!supportsRecipeType(workBuilding.getBuildingType()))
         return false; // e.g. a carpenter can't smelt, even if there happens to be a furnace in their house

      furnaceBlockEntity = null; // it may have been removed since the last time
      workBuilding.getBounds().traverseBlocksWithin(traversal -> {
         BlockEntity blockEntity = level.getBlockEntity(traversal.getCurrentBlockPos());

         if (!(blockEntity instanceof AbstractFurnaceBlockEntity f))
            return;

         if (isCorrectFurnaceBlock(f)) {
            this.furnaceBlockEntity = f;
            traversal.terminate();
         }

         if (level.canSeeSky(traversal.getCurrentBlockPos()))
            traversal.skipToNextXZ();
      });

      if (!(getWorkBuilding().getBehaviour() instanceof ArtisanHouseBehaviour behaviour))
         return false;

      cookingMachine = getProductionMachine(behaviour.getRecipeProductionSystem());

      if (furnaceBlockEntity == null && !cookingMachine.getOrders().isEmpty())
         notifyMissingWorkBlock(villager, getFurnaceBlock());
      else
         resolveMissingWorkBlockNotification();

      if (furnaceBlockEntity == null)
         return false;

      List<Container> ingredientChests = getWorkBuilding().chests();
      List<Container> outputChests = collectContainers(findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE));

      if (isCooking(level)) {

         if (canTakeFromSlot(villager.getWorkOutputInventory(), 2)) {
            decision = FurnaceUsageDecision.EXTRACT_COOKED_GOODS;
            return true;
         }

         decision = FurnaceUsageDecision.LET_THEM_COOK;
         return false; // the current order is cooking. there is nothing take out yet. let it cook.
      } else if (!furnaceIsCompletelyEmpty()) {
         // we are no longer cooking, or it's time for another production bill.
         // go to the furnace and extract everything so that we can decide what to next
         decision = FurnaceUsageDecision.EXTRACT_EVERYTHING;
         return true;
      }

      Optional<PendingProduction> nextOrder =
            cookingMachine.tryAdvanceToProcessableOrder(ingredientChests, outputChests);

      if (nextOrder.isPresent() && chooseFurnaceLoad(nextOrder.get(), level).isPresent()) {
         decision = FurnaceUsageDecision.PLACE_NEW_ITEMS;
         return true; // the next order already has ingredients in worksite chests. We can go ahead and start processing
         // it.
      }

      decision = FurnaceUsageDecision.IMPORT_MISSING_ITEMS;

      // if we are here, we are either missing ingredients or fuel.
      // we need to import them

      if (getBehaviourCooldowns().hasCooldown(Cooldowns.AWAITING_DELIVERY, level.getGameTime()))
         return false; // the spouse is still bringing ingredients over, we can wait a while before trying to reattempt
                       // the delivery

      // requirements split by cooking ingredients + fuel.
      // The reason for the split is that cooking ingredients + fuel may be imported from different buildings.
      var separated = createIngredientsRequirementsForAllRecipes(outputChests, level);
      List<BuildingStockRequirement> ingredientRequirements = separated.getFirst();
      List<BuildingStockRequirement> fuelRequirements = separated.getSecond();
      List<BuildingStockRequirement> allRequirements = new LinkedList<>(ingredientRequirements);
      allRequirements.addAll(fuelRequirements);

      // ensure that no-one can take away ingredients from this building, including this villager when taking items
      // for other activities (e.g. offloading home items at the storehouse)
      reserveRequiredItems(villager, "smelting_production", getWorkBuilding(), allRequirements);

      String party = reservationPartyKey(villager);

      Set<BuildingType> suppliers = getWorkBuilding().getBuilding().getBuildingType().maySupplyFrom().get();
      List<LoadedBuilding> ingredientImportBuildings = findBuildingsInSettlement(b -> {
         BuildingType buildingType = b.getBuilding().getBuildingType();
         return buildingType.is(BuildingTypes.STOREHOUSE) || suppliers.contains(buildingType);
      });

      // fetch either cooking ingredients...
      Optional<TransferToBuildingInstruction> fetch =
            TransferToBuildingInstruction.createIfAnyMetFromSourceBuildings(
                  villager,
                  new ReservationKey(party, "cooking_ingredients"),
                  ingredientRequirements,
                  getWorkBuilding(),
                  ingredientImportBuildings);

      // ... or fuel (only one or the other at a time)
      if (fetch.isEmpty()) {

         List<LoadedBuilding> fuelImportBuildings = findBuildingsInSettlement(b -> {
            BuildingType buildingType = b.getBuilding().getBuildingType();
            return buildingType.is(BuildingTypes.STOREHOUSE)
                  || (buildingType.fuelSupplier() && !b.equals(getWorkBuilding()));
         });

         fetch =
               TransferToBuildingInstruction.createIfAnyMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, "cooking_fuel"),
                     fuelRequirements,
                     getWorkBuilding(),
                     fuelImportBuildings);
      }

      if (fetch.isPresent()) {
         var fetchFinal = fetch.get();
         boolean delegated = tryDelegateToSpouse(villager, (hauler, haulerStateMachine) -> {
            hauler.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), fetchFinal);
            haulerStateMachine.queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
         });

         if (delegated)
            // start waiting for the delivery (do not try to delegate again as the items should arrive soon)
            getBehaviourCooldowns()
                  .startCooldown(Cooldowns.AWAITING_DELIVERY, AWAITING_DELIVERY_DURATION, level.getGameTime());
         else
            getStateMachine().queueActionOnce(this.getState());
      } else if (!allRequirements.isEmpty()) {
         // there are requirements for bills that we aren't able to fetch from anywhere at the moment
         if (cookingMachine.someActiveBillsAreMissingIngredients()) {
            notifyMissingIngredients(villager);
         } else if (nextOrder.isPresent()) {
            // if we cannot produce but all our ingredients are satisfied, it's because we are missing fuel
            ItemStack icon = new ItemStack(Items.CHARCOAL);
            missingfuelNotification = missingFuel("missing_cooking_fuel", villager.getInfo(), icon.getItem()).build();
            NotificationService.INSTANCE.sendNotification(missingfuelNotification);
         }
      }

      return false;
   }

   protected void notifyMissingIngredients(CivilizedVillager villager) {
      int randomIndex = villager.getRandom().nextInt(cookingMachine.getUnableToStartRecipes().size());
      ItemStack icon = cookingMachine.getUnableToStartRecipes().get(randomIndex);
      missingIngredientsNotification =
            Notification.missingIngredients("missing_cooking_ingredients", villager.getInfo(), icon.getItem()).build();
      NotificationService.INSTANCE.sendNotification(missingIngredientsNotification);
   }

   private boolean canTakeFromSlot(SimpleContainer villagerInventory, int slot) {
      ItemStack cookedGoods = furnaceBlockEntity.getItem(slot);
      if (cookedGoods.isEmpty())
         return false;

      return furnaceBlockEntity.canTakeItem(villagerInventory, slot, cookedGoods);
   }

   private @NotNull Pair<List<BuildingStockRequirement>, List<BuildingStockRequirement>> createIngredientsRequirementsForAllRecipes(
         List<Container> outputChests,
         ServerLevel level) {

      List<BuildingStockRequirement> cookingIngredientRequirements = new ArrayList<>();
      List<BuildingStockRequirement> fuelRequirements = new ArrayList<>();
      for (SingleItemRecipeOrder productionOrder : cookingMachine.getOrders()) {

         int finalProductDeficit = productionOrder.calculateFinalProductDeficit(outputChests);
         if (finalProductDeficit <= 0)
            // there is no reason to transport ingredients for bills that are already satisfied
            continue;

         List<BuildingStockRequirement> cookingIngredientsRequirements =
               productionOrder.createStandardIngredientRequirements(0, finalProductDeficit);

         // A better solution would be to let the RecipeType influence the batch size
         BuildingStockRequirement createFuelRequirement =
               createFuelRequirement(
                     1,
                     productionOrder,
                     3 /* Currently, fuel is quite a competed-for resource so it's best not to take too much */,
                     level);

         cookingIngredientRequirements.addAll(cookingIngredientsRequirements);
         fuelRequirements.add(createFuelRequirement);
      }
      return Pair.of(cookingIngredientRequirements, fuelRequirements);
   }

   private BuildingStockRequirement createFuelRequirement(
         int recipeSlot,
         SingleItemRecipeOrder productionOrder,
         int amount,
         ServerLevel level) {

      RecipeSlotType fuelSlot = productionOrder.getBill().getProductionType().recipeSlots().get(recipeSlot);

      ItemFilter itemFilter = productionOrder.getBill().getItemFilters().getFilter(recipeSlot);
      // note that RecipeSlotType#getBurnTime's implementation in 26.3 gives the correct fuel burn time for Blast
      // Furnaces and Smokers. Pre-26.3, there was a bug in this behaviour. For a pre 26.3 backport, extra code may be
      // needed to preserve this correct behaviour.
      Comparator<ItemStack> preference = Comparator.comparingInt(i -> -RecipeSlotType.getBurnTime(i, level));

      BuildingStockRequirement requirement =
            new BuildingStockRequirement(
                  String.format(
                        "%s:%s:fuel",
                        productionOrder.getBill().getProductionType(),
                        productionOrder.getBill().getMinecraftRecipeName()),
                  i -> fuelSlot.isItemAllowed(i, level) && itemFilter.acceptsItem(i),
                  preference,
                  1,
                  amount,
                  productionOrder.getBill().getDisplayItem());
      // makes it so that duplicate ingredients are still taken
      requirement.disregardExistingCarriedStock(true);

      return requirement;
   }

   protected abstract CookingMachine getProductionMachine(RecipeProductionSystem recipeProductionSystem);

   protected abstract RecipeType<? extends AbstractCookingRecipe> getRecipeType();

   private boolean supportsRecipeType(BuildingType buildingType) {
      for (ProductionType productionType : buildingType.supportedProductionTypes()) {
         if (productionType.recipeType() == getRecipeType())
            return true;
      }
      return false;
   }

   protected abstract boolean isCorrectFurnaceBlock(AbstractFurnaceBlockEntity furnaceBlockEntity);

   protected abstract Block getFurnaceBlock();

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);

      if (getRecipeType() != cookingMachine.getProductionType().recipeType())
         throw new IllegalStateException("getRecipeType and CookingMachine's recipeType do not match.");

      NotificationService.INSTANCE.resolveNotification(missingIngredientsNotification);
      NotificationService.INSTANCE.resolveNotification(missingfuelNotification);
      travelHelper = new MediumDistanceTravelTask(villager, furnaceBlockEntity.getBlockPos(), 2);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getEquipment().stopShowingInMainHand();
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager villager, long gameTime) {
      return villager.getBrain().checkMemory(MemoryModuleType.JOB_SITE, MemoryStatus.VALUE_PRESENT);
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      if (furnaceBlockEntity.isRemoved()) {
         doStop(level, villager, gameTime);
         return;
      }

      villager.getBrain()
            .setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(furnaceBlockEntity.getBlockPos()));

      if (decision == FurnaceUsageDecision.EXTRACT_COOKED_GOODS) {
         extractFurnaceItems(villager, 2);
         dumpInventoryToChests(villager.getWorkOutputInventory(), getWorkBuilding().chests());
         startUsageCooldown(gameTime);
      } else if (decision == FurnaceUsageDecision.EXTRACT_EVERYTHING) {
         extractFurnaceItems(villager, 0);
         extractFurnaceItems(villager, 1);
         extractFurnaceItems(villager, 2);
         dumpInventoryToChests(villager.getWorkOutputInventory(), getWorkBuilding().chests());
      } else if (decision == FurnaceUsageDecision.PLACE_NEW_ITEMS) {

         List<Container> ingredientChests = getWorkBuilding().chests();
         List<Container> outputChests = collectContainers(findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE));

         Optional<PendingProduction> nextOrder =
               cookingMachine.tryAdvanceToProcessableOrder(ingredientChests, outputChests);
         if (nextOrder.isEmpty()) {
            // for some reason, there was nothing to cook, yet there was when we started this behaviour.
            // startVisitCooldown(gameTime);
            doStop(level, villager, gameTime);
            return;
         }

         Optional<FurnaceLoad> load = chooseFurnaceLoad(nextOrder.get(), level);
         if (load.isEmpty()) {
            // someone took the fuel in the meantime
            doStop(level, villager, gameTime);
            return;
         }

         // there shouldn't be anything in the furnace here, remove it just in case
         extractFurnaceItems(villager, 0);
         extractFurnaceItems(villager, 1);
         extractFurnaceItems(villager, 2);

         if (!furnaceIsCompletelyEmpty()) { // just in case the villager's inventory is full
            doStop(level, villager, gameTime);
            return;
         }

         furnaceBlockEntity.setItem(0, load.get().ingredient().aggregateStack());
         furnaceBlockEntity.setItem(1, load.get().fuel().aggregateStack());

         nextOrder.get().output().consumeIngredients(List.of(load.get().ingredient(), load.get().fuel()));

         startUsageCooldown(gameTime);
      }

      villager.swingMainHand();
      villager.addWorkExhaustion(1);

      doStop(level, villager, gameTime);
   }

   private record FurnaceLoad(PendingProductionOutput.ConsumableIngredientStack ingredient,
         PendingProductionOutput.ConsumableIngredientStack fuel) {
   }

   /**
    * Chooses what to put in the furnace for the next batch. Empty if there is no fuel for it.
    */
   private Optional<FurnaceLoad> chooseFurnaceLoad(PendingProduction production, ServerLevel level) {
      PendingProductionOutput output = production.output();
      PendingProductionOutput.ConsumableIngredientStack ingredient = output.getConsumableIngredients().getFirst();

      // asking for a whole stack shows which fuel would be used, then only as much of it as the batch needs is kept.
      // Asking for fewer could pick a worse fuel, since the search stops as soon as it has found enough
      PendingProductionOutput.ConsumableIngredientStack availableFuel =
            output.getConsumableFuel(1, production.order(), ingredient, FUEL_SLOT_CAPACITY, level);

      int ingredientCount = ingredient.aggregateStack().getCount();
      if (availableFuel.isEmpty() && ingredientCount > 1) {
         // the ingredient might be the only fuel there is (e.g. logs when making charcoal), so keep one back to burn
         ingredient = limitTo(ingredient, ingredientCount - 1);
         availableFuel = output.getConsumableFuel(1, production.order(), ingredient, FUEL_SLOT_CAPACITY, level);
      }

      if (availableFuel.isEmpty())
         return Optional.empty();

      int fuelNeeded = fuelNeededToCook(ingredient.aggregateStack(), availableFuel.aggregateStack(), level);
      return Optional.of(new FurnaceLoad(ingredient, limitTo(availableFuel, fuelNeeded)));
   }

   private int fuelNeededToCook(ItemStack ingredients, ItemStack fuel, ServerLevel level) {
      int burnDuration = RecipeSlotType.getBurnTime(fuel, level);
      if (fuel.isEmpty() || burnDuration <= 0)
         return 1;

      int cookingTime =
            findCookingRecipe(getRecipeType(), new SingleRecipeInput(ingredients), level)
                  .map(recipe -> recipe.value().cookingTime())
                  .orElse(DEFAULT_COOKING_TIME);

      // use ceilDiv to avoid losing the remainder which may result in choosing a fuel count that's slightly below what
      // we actually to cook the full stack
      int fuelNeeded = Math.ceilDiv(ingredients.getCount() * cookingTime, burnDuration);
      int fuelSlotLimit = Math.min(FUEL_SLOT_CAPACITY, fuel.getMaxStackSize());
      return Math.clamp(fuelNeeded, 1, fuelSlotLimit);
   }

   /**
    * The first {@code count} items of the stack, taken from its sub-stacks in order.
    */
   private static PendingProductionOutput.ConsumableIngredientStack limitTo(
         PendingProductionOutput.ConsumableIngredientStack stack,
         int count) {
      PendingProductionOutput.ConsumableIngredientStack limited =
            new PendingProductionOutput.ConsumableIngredientStack();

      int remaining = count;
      for (PendingProductionOutput.SourceIngredientSubStack subStack : stack.subStacks()) {
         if (remaining <= 0)
            break;

         int taken = Math.min(remaining, subStack.itemStack().getCount());
         limited.add(
               new PendingProductionOutput.SourceIngredientSubStack(
                     subStack.itemStack().copyWithCount(taken),
                     subStack.sourceContainer(),
                     subStack.sourceContainerSlot()));
         remaining -= taken;
      }

      return limited;
   }

   private static <T extends AbstractCookingRecipe> Optional<RecipeHolder<T>> findCookingRecipe(
         RecipeType<T> recipeType,
         SingleRecipeInput input,
         ServerLevel level) {
      return level.recipeAccess().getRecipeFor(recipeType, input, level);
   }

   public boolean isCooking(ServerLevel level) {
      if (!isBurning(level))
         return false;

      ItemStack input = furnaceBlockEntity.getItem(0);
      if (input.isEmpty())
         return false;

      SingleRecipeInput recipeInput = new SingleRecipeInput(input);
      Optional<? extends RecipeHolder<? extends AbstractCookingRecipe>> recipe =
            findCookingRecipe(getRecipeType(), recipeInput, level);
      if (recipe.isEmpty())
         return false;

      // the result has to fit in the output slot, or the furnace stalls
      ItemStack result = recipe.get().value().assemble(recipeInput);
      ItemStack output = furnaceBlockEntity.getItem(2);
      if (output.isEmpty())
         return true;

      int maxStackSize = Math.min(furnaceBlockEntity.getMaxStackSize(), output.getMaxStackSize());
      return ItemStack.isSameItemSameComponents(output, result)
            && output.getCount() + result.getCount() <= maxStackSize;
   }

   public boolean isBurning(Level level) {
      return level.getBlockState(furnaceBlockEntity.getBlockPos()).getValue(AbstractFurnaceBlock.LIT);
   }

   private void startUsageCooldown(long gameTime) {
      getBehaviourCooldowns().startCooldown(Cooldowns.START, Duration.of(15, ChronoUnit.SECONDS), gameTime);
   }

   protected boolean furnaceIsCompletelyEmpty() {
      return furnaceBlockEntity.isEmpty();
   }

   protected boolean extractFurnaceItems(CivilizedVillager villager, int furnaceSlot) {
      ItemStack item = furnaceBlockEntity.getItem(furnaceSlot);
      if (item.isEmpty())
         return false;
      if (!furnaceBlockEntity.canTakeItem(villager.getWorkOutputInventory(), furnaceSlot, item))
         return false;

      ItemStack remainder = villager.getWorkOutputInventory().addItem(item);
      furnaceBlockEntity.setItem(furnaceSlot, remainder);
      int taken = item.getCount() - remainder.getCount();

      if (furnaceSlot == 2) {
         villager.addWorkExhaustion(taken);
         cookingMachine.consumeTokens(taken);
         gainWorkXp(villager, taken * VillagerXpValues.XP_SMELT_ITEM);
      } else if (taken > 0)
         villager.addWorkExhaustion(1);

      return true;
   }

   public static Notification.NotificationBuilder missingFuel(String type, VillagerInfo info, Item item) {

      if (info.getSettlementId() == null)
         throw new IllegalArgumentException("Villager's settlementId must not be null");

      ItemStack icon = new ItemStack(item);
      Component headline = Component.translatable("notification.worker.missing_fuel.cooking", icon.getItemName());

      Component detail =
            Component.translatable(
                  "notification.worker.missing_fuel.generic.cooking",
                  info.getFirstName(),
                  info.getOccupation().translation(),
                  icon.getItemName());

      return Notification.workBlockedNotification(type, info, headline, detail, icon);
   }
}
