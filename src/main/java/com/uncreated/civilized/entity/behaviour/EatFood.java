package com.uncreated.civilized.entity.behaviour;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.jetbrains.annotations.NotNull;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.entity.LoadedBuildings;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TakeToInventoryInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.VisitorBehaviour;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.entity.data.mood.VillagerMood;
import com.uncreated.civilized.item.CurrencyItem;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import lombok.extern.log4j.Log4j2;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * Eats food from its logistics inventory, one item at a time, until it is no longer hungry. When it has no food on it,
 * it first fetches some from a viable building (food vendor, home or storehouse).
 */
@Log4j2
public class EatFood extends StatefulBehaviour {

   private static final String FOOD_RESERVATION_NAME = "food";
   private static final int PARTICLES_PER_BITE = 5;

   /** Fetching one item at a time keeps villagers from hoarding food that others in the settlement could eat. */
   private static final InventoryStockRequirement FOOD_REQUIREMENT =
         new InventoryStockRequirement(
               "food",
               EatFood::isViableFood,
               bestFoodFirst(),
               1,
               1,
               CivilizedVillager::getLogisticsInventory);

   public static @NotNull Comparator<ItemStack> bestFoodFirst() {
      return (i1, i2) -> -compareFood(i1, i2);
   }

   /** The food item in the villager's hand. Empty when the villager is between items. */
   private ItemStack eatingFood = ItemStack.EMPTY;
   private int eatingTicksRemaining;

   public EatFood(BehaviourState state) {
      super(state);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {

      if (!villager.getHunger().shouldEat())
         return false;

      if (findSlotOfMostSatiatingFood(villager.getLogisticsInventory()) != -1)
         return true;

      tryFetchFood(villager);
      return false;
   }

   private void tryFetchFood(CivilizedVillager villager) {

      Optional<VisitorBehaviour> visitor = VisitorBehaviour.tryGet(villager);
      if (visitor.isPresent() && !visitor.get().canBuyFood())
         return; // some visitors cannot buy food

      // visitors eat at the settlement they're visiting
      UUID settlementId = villager.getInfo().getOwnOrHostSettlementId();
      if (settlementId == null)
         return;

      Set<Building> buildings = ServerBuildingsStore.INSTANCE.findForSettlement(settlementId);

      List<LoadedBuilding> foodSources =
            buildings.stream()
                  .filter(
                        b -> b.getBuildingType().isFoodVendor()
                              || b.getBuildingId().equals(villager.getInfo().getHomeBuildingId())
                              || b.getBuildingType().is(BuildingTypes.STOREHOUSE))
                  // prefer closest buildings
                  .sorted(
                        Comparator.comparingDouble(
                              b -> b.getBounds().getEncapsulatingAABB().distanceToSqr(villager.position())))
                  // prefer food vendor buildings over others
                  .sorted(Comparator.comparing(b -> !b.getBuildingType().isFoodVendor()))
                  // only loaded buildings can be taken from
                  .map(LoadedBuildings::checkLoaded)
                  .flatMap(Optional::stream)
                  .toList();

      if (foodSources.isEmpty())
         return; // can't fetch food if there is nowhere to fetch it from

      Optional<TakeToInventoryInstruction> instruction =
            TakeToInventoryInstruction.createIfMetFromSourceBuildings(
                  villager,
                  new ReservationKey(reservationPartyKey(villager), FOOD_RESERVATION_NAME),
                  FOOD_REQUIREMENT,
                  foodSources);

      if (instruction.isEmpty())
         return; // none of the buildings have food in stock

      villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
      getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
      getStateMachine().queueActionOnce(this.getState());
   }

   public static boolean isViableFood(ItemStack itemStack) {
      // some items tagged as food can't be eaten from the hand, e.g. cake
      return itemStack.has(DataComponents.FOOD) && itemStack.is(Tags.Items.FOODS)
            && !itemStack.is(Tags.Items.FOODS_RAW_FISH) && !itemStack.is(Tags.Items.FOODS_RAW_MEAT);
   }

   private static int findSlotOfMostSatiatingFood(SimpleContainer inventory) {
      int bestSlot = -1;

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack stack = inventory.getItem(i);
         if (!isViableFood(stack) || stack.get(DataComponents.FOOD) == null)
            continue;

         if (bestSlot == -1 || compareFood(stack, inventory.getItem(bestSlot)) > 0)
            bestSlot = i;
      }

      return bestSlot;
   }

   public static int compareFood(ItemStack item1, ItemStack item2) {
      FoodProperties food1 = item1.get(DataComponents.FOOD);
      FoodProperties food2 = item2.get(DataComponents.FOOD);
      if (food1 == null && food2 == null)
         return 0; // both items are not food - don't bother with extra checks

      // foods that are also drinks (e.g. honey bottles) are less preferred over other regular food items - this is
      // mostly to stop villagers eating raw honey if they have other options
      if (item1.is(Tags.Items.DRINKS) && !item2.is(Tags.Items.DRINKS))
         return -1;
      else if (!item1.is(Tags.Items.DRINKS) && item2.is(Tags.Items.DRINKS))
         return 1;

      int nutrition1 = food1 != null ? food1.nutrition() : -1;
      int nutrition2 = food2 != null ? food2.nutrition() : -1;

      // first compare nutrition
      int nutritionComparison = Integer.compare(nutrition1, nutrition2);

      // if nutrition values are different, return the result immediately
      if (nutritionComparison != 0) {
         return nutritionComparison;
      }

      // otherwise, if nutrition values are identical, compare saturation
      float saturation1 = food1 != null ? food1.saturation() : -1;
      float saturation2 = food2 != null ? food2.saturation() : -1;

      return Float.compare(saturation1, saturation2);
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      eatingFood = ItemStack.EMPTY;
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      // put back the food that was interrupted while being eaten
      if (isHoldingEatingFood(villager)) {
         villager.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         putAway(level, villager, eatingFood);
      }
      eatingFood = ItemStack.EMPTY;
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      SimpleContainer inventory = villager.getLogisticsInventory();

      if (eatingFood.isEmpty()) {
         // done with the last item: keep going only while still hungry and there is food left
         if (!villager.getHunger().shouldEat() || !startEatingNextFood(villager, inventory)) {
            doStop(level, villager, gameTime);
            return;
         }
      }

      if (!isHoldingEatingFood(villager)) {
         // the food was taken out of the villager's hand while being eaten, e.g. to equip a weapon
         eatingFood = ItemStack.EMPTY;
         return;
      }

      eatingTicksRemaining--;

      Consumable consumable = eatingFood.get(DataComponents.CONSUMABLE);
      if (consumable != null && consumable.shouldEmitParticlesAndSounds(eatingTicksRemaining))
         emitEatingEffects(level, villager, eatingFood, consumable);

      if (eatingTicksRemaining <= 0)
         finishEating(level, villager);
   }

   private boolean isHoldingEatingFood(CivilizedVillager villager) {
      return !eatingFood.isEmpty() && villager.getMainHandItem() == eatingFood;
   }

   private boolean startEatingNextFood(CivilizedVillager villager, SimpleContainer inventory) {
      int slot = findSlotOfMostSatiatingFood(inventory);
      if (slot == -1)
         return false;

      ItemStack food = inventory.getItem(slot).copyWithCount(1);
      if (!villager.getEquipment().holdInMainHand(food))
         return false;

      inventory.removeItem(slot, 1);
      eatingFood = food;

      Consumable consumable = eatingFood.get(DataComponents.CONSUMABLE);
      eatingTicksRemaining =
            consumable != null ? consumable.consumeTicks() : (int) (Consumable.DEFAULT_CONSUME_SECONDS * 20);
      return true;
   }

   private void finishEating(ServerLevel level, CivilizedVillager villager) {
      FoodProperties foodProperties = eatingFood.get(DataComponents.FOOD);

      // this applies the food's own effects (e.g. golden apples), plays the final sound, and uses up the item. Whatever
      // it leaves behind, such as a bowl from stew, goes into the inventory
      ItemStack leftover = eatingFood.finishUsingItem(level, villager);
      villager.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
      eatingFood = ItemStack.EMPTY;
      putAway(level, villager, leftover);

      if (foodProperties != null) {
         villager.getHunger().eat(foodProperties);
         rememberMeal(villager.getMood(), foodProperties, level.getOverworldClockTime());

         boolean isVisitor = VisitorBehaviour.tryGet(villager).isPresent();
         if (isVisitor)
            payForMeal(level, villager, foodProperties);
      }
   }

   private void payForMeal(ServerLevel level, CivilizedVillager villager, FoodProperties foodProperties) {
      Optional<LoadedBuilding> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.getOnPos(), level)
                  .flatMap(LoadedBuildings::checkLoaded);
      if (enclosingBuilding.isEmpty())
         return;

      int foodCurrencyCost = Math.round((foodProperties.nutrition() + foodProperties.saturation()) / 4f);
      CurrencyItem.credit(enclosingBuilding.get().chests(), foodCurrencyCost);
   }

   private void rememberMeal(VillagerMood mood, FoodProperties food, long dayTime) {
      Optional<ActiveMemoryMoodModifier> memory = MoodModifiers.Memory.ATE_MEAL.tryCreate(food.nutrition(), dayTime);
      if (memory.isEmpty())
         return;

      // a lesser meal doesn't replace the memory of a better one
      Optional<ActiveMemoryMoodModifier> lastMealMemory = mood.findMemory(MoodModifiers.Memory.ATE_MEAL);
      if (lastMealMemory.isPresent() && lastMealMemory.get().value() > memory.get().value())
         return;

      mood.addMemory(memory.get());
   }

   private void putAway(ServerLevel level, CivilizedVillager villager, ItemStack item) {
      ItemStack remainder = villager.getLogisticsInventory().addItem(item);
      if (!remainder.isEmpty())
         remainder = villager.getEquipment().getOverflowInventory().addItem(remainder);
      if (!remainder.isEmpty())
         villager.spawnAtLocation(level, remainder);
   }

   private static void emitEatingEffects(
         ServerLevel level,
         CivilizedVillager villager,
         ItemStack food,
         Consumable consumable) {
      // no particles are spawned on the server by this, only the eating sound is played
      consumable.emitParticlesAndSounds(villager.getRandom(), villager, food, 0);

      if (!consumable.hasConsumeParticles())
         return;

      Vec3 mouth = villager.getEyePosition().add(villager.getLookAngle().scale(0.4)).subtract(0, 0.15, 0);
      level.sendParticles(
            new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(food)),
            mouth.x,
            mouth.y,
            mouth.z,
            PARTICLES_PER_BITE,
            0.1,
            0.05,
            0.1,
            0.05);
   }
}
