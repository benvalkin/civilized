package com.uncreated.civilized.entity.behaviour.worker.rancher;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import javax.annotation.Nullable;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TakeToInventoryInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.core.building.state.animalfarm.AnimalFarmState;
import com.uncreated.civilized.core.notifications.Delay;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationService;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

public class BreedAnimals<T extends Animal> extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   private static final int WORK_INTERVAL_TICKS = 20;
   private long lastWorkTime;
   private int workIntervalTicks;
   private MediumDistanceTravelTask travelHelper;
   private ItemStack handHeld;
   private Class<? extends Animal> animalFarmMobType;
   @Nullable
   private Notification missingLivestockNotification;

   public BreedAnimals() {
      super(WorkStates.BREEDING_ANIMALS, true, 120 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      animalFarmMobType = getWorksite().getBuilding().getBuildingType().animalFarmMobType();
      Objects.requireNonNull(animalFarmMobType, "worksite is expected to be an animal farm");

      List<Animal> totalAnimals = getTotalAnimals(level, animalFarmMobType);

      if (totalAnimals.isEmpty()) {
         missingLivestockNotification = noLivestockNotification(villager);
         NotificationService.INSTANCE.sendNotification(
               missingLivestockNotification,
               Delay.of(Duration.of(1, ChronoUnit.MINUTES), p -> villager.getBrain().isActive(Activity.WORK)));
         return false;
      }

      NotificationService.INSTANCE.resolveNotification(missingLivestockNotification);

      if (totalAnimals.size() > 8)
         return false;

      String party = reservationPartyKey(villager);

      AnimalFarmState animalFarmState = (AnimalFarmState) getWorksite().getBuilding().getState();
      InventoryStockRequirement animalFoodRequirement = animalFarmState.getAnimalFoodRequirement();

      if (totalAnimals.size() > 2) {
         // if there enough total animals to breed, reserve the minimum viable animal food at the storehouse
         findStorehouse(getSettlement()).ifPresent(storehouse -> {
            storehouse.placeReservation(
                  new ReservationKey(party, animalFoodRequirement.key() + "_static"),
                  animalFoodRequirement.filter(),
                  animalFoodRequirement.minimumAcceptableAmount());
         });
         // rancher can also take food items from the farmer, but they will not reserve them there (which makes
         // reasonable sense)
      }

      List<Animal> breedableAnimals = getBreedableAnimals(level, animalFarmMobType);
      if (breedableAnimals.size() < 2) {
         return false;
      }

      InventoryStockRequirement.StockResult carrying = animalFoodRequirement.evaluate(villager);
      if (!carrying.satisfied()) {
         Optional<TakeToInventoryInstruction> instruction =
               TakeToInventoryInstruction.createIfMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, animalFoodRequirement.key()),
                     animalFoodRequirement,
                     findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE, BuildingTypes.FARMER_HOUSE));
         if (instruction.isPresent()) {
            villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
            getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            getStateMachine().queueActionOnce(this.getState());
         } else {
            notifyMissingItem(missingAnimalFoodNotification(villager, animalFarmState));
         }

         return false;
      }

      resolveMissingItemNotification();
      this.handHeld = carrying.stock().getItemStacks().getFirst();
      assert this.handHeld.getCount() >= 2;
      return true;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      workIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(WORK_INTERVAL_TICKS, villager.getMood().currentMoodLevel());
      AABB tooCloseBounds = getWorksite().getBuilding().getBounds().getEncapsulatingAABB();
      AABB closeEnoughBounds = tooCloseBounds.inflate(4);

      travelHelper =
            new MediumDistanceTravelTask(
                  villager,
                  getWorksite().getBuilding().getBlockPos(),
                  (v, d, closEnough) -> closeEnoughBounds.contains(v.position()),
                  Math.max((int) closeEnoughBounds.getXsize() / 2, (int) closeEnoughBounds.getZsize() / 2));

      villager.getEquipment().showInMainHand(handHeld);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getEquipment().stopShowingInMainHand();

      if (travelHelper.isJourneySuccessful())
         pickUpDroppedItemsAtWorksite(level, villager);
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

      if (gameTime - lastWorkTime > workIntervalTicks) {

         lastWorkTime = gameTime;

         Optional<Animal> animal = getBreedableAnimals(level, animalFarmMobType).stream().findAny();
         if (animal.isEmpty()) {
            doStop(level, villager, gameTime);
            return;
         }

         Optional<ItemStack> animalFoodItemsInventory =
               getAnimalFoodItemsInventory(villager, animal.get()).stream().findAny();
         if (animalFoodItemsInventory.isEmpty()) {
            doStop(level, villager, gameTime);
            return;
         }

         villager.swingMainHand();
         villager.addWorkExhaustion(1);

         animal.get().setInLove(null);
         villager.getWorkInputInventory().removeItemType(animalFoodItemsInventory.get().getItem(), 1);
         gainWorkXp(villager, VillagerXpValues.XP_BREED_ANIMALS);
      }
   }

   protected List<Animal> getBreedableAnimals(ServerLevel level, Class<? extends Animal> animalFarmMobType) {
      return level.getEntitiesOfClass(
            Animal.class,
            getWorksite().getBuilding().getBounds().getInteriorAABB(),
            a -> animalFarmMobType.isInstance(a) && !a.isBaby() && !a.isInLove() && a.canFallInLove()
                  && a.getAge() == 0);
   }

   protected List<Animal> getTotalAnimals(ServerLevel level, Class<? extends Animal> animalFarmMobType) {
      return level.getEntitiesOfClass(
            Animal.class,
            getWorksite().getBuilding().getBounds().getInteriorAABB(),
            animalFarmMobType::isInstance);
   }

   private List<ItemStack> getAnimalFoodItemsInventory(CivilizedVillager villager, Animal animal) {
      return villager.getWorkInputInventory().getItems().stream().filter(animal::isFood).toList();
   }

   private static Notification.NotificationBuilder missingAnimalFoodNotification(
         CivilizedVillager villager,
         AnimalFarmState animalFarmState) {
      ItemStack food = animalFarmState.getFoodSlot(0);
      return Notification.missingItem(
            "missing_animal_food",
            villager.getInfo(),
            Component.translatable("notification.worker.item.animal_food"),
            food);
   }

   private Notification noLivestockNotification(CivilizedVillager villager) {
      return Notification
            .workBlockedNotification(
                  "missing_livestock",
                  villager.getInfo(),
                  Component.translatable("notification.worker.no_livestock"),
                  Component.translatable(
                        "notification.worker.no_livestock.detail",
                        villager.getInfo().getFirstName(),
                        villager.getInfo().getOccupation().translation(),
                        getWorksite().getBuilding().getBuildingType().translation()),
                  new ItemStack(Items.LEAD))
            .build();
   }
}
