package com.uncreated.civilized.entity.behaviour.worker.common.logistics;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.logistics.AggregateItemStack;
import com.uncreated.civilized.core.building.logistics.hauling.ItemReservation;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.ConditionalHaulingInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.DropOffItemsInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TransferToBuildingInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.ItemStockRequirement;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import com.uncreated.civilized.util.ContainerHelper;
import com.uncreated.civilized.util.ContainerItemReference;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

public class TakeItemsToInventory extends WorkTaskBehaviour {
   private MediumDistanceTravelTask travelHelper;

   public TakeItemsToInventory() {
      super(WorkStates.TAKING_ITEMS_TO_INVENTORY, false, 120 * 20, 30 * 20);
   }

   private ConditionalHaulingInstruction<? extends ItemStockRequirement> haulingInstruction;
   private LoadedBuilding currentSourceBuilding;
   private Set<LoadedBuilding> visitedBuildings = new LinkedHashSet<>(3);

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {

      if (!super.checkExtraStartConditions(level, villager))
         return false;

      Optional<ConditionalHaulingInstruction<? extends ItemStockRequirement>> haulingInstructionMemory =
            villager.getBrain().getMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get());
      if (haulingInstructionMemory.isEmpty())
         return false;

      haulingInstruction = haulingInstructionMemory.get();

      Optional<LoadedBuilding> nextBuilding = findNextBuildingWithStock(villager);
      if (nextBuilding.isEmpty()) {
         // no more buildings to check, all seemed to be empty
         eraseMemory(villager);
         return false;
      }

      acceptNextTargetBuilding(villager, nextBuilding.get());

      // we don't check if the requirement is already satisfied during start attempts.
      // this is only done after picking up.
      return true;
   }

   private Optional<LoadedBuilding> findNextBuildingWithStock(CivilizedVillager villager) {
      for (int i = 0; i < haulingInstruction.sourceBuildings().size(); i++) {

         LoadedBuilding candidateBuilding = haulingInstruction.sourceBuildings().get(i);
         if (visitedBuildings.contains(candidateBuilding))
            continue;

         // a building is worth visiting when it stocks anything for a requirement the villager still needs items for
         if (haulingInstruction.hasUsefulStock(villager, candidateBuilding))
            return Optional.of(candidateBuilding);
      }
      return Optional.empty();
   }

   @Nullable
   private Component sampleItemName;

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      visitedBuildings.clear();
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      visitedBuildings.clear();
      eraseMemory(villager); // TODO: bug: queuing two of this behaviour back will not work properly if we erase the
                             // memory here (the second one's memory will be erased. We need a smarter system that
                             // allows memories to be queued along with behavior states.

      // cancel any reservations we've made in case this activity stops early
      if (currentSourceBuilding != null)
         currentSourceBuilding.cancelReservation(haulingInstruction.reservationKey());
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long tickTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(tickTime);
         return;
      }

      takeItems(level, villager, tickTime);
   }

   protected void takeItems(ServerLevel level, CivilizedVillager villager, long tickTime) {

      ConditionalHaulingInstruction.HaulDecision haulDecision =
            haulingInstruction.takeItemsUntilSatisfied(villager, currentSourceBuilding);

      // now we have successfully taken everything we can from this building
      currentSourceBuilding.cancelReservation(haulingInstruction.reservationKey());
      // 'visited' means we tried to take from this building, regardless of whether there were items in it
      visitedBuildings.add(currentSourceBuilding);

      if (haulDecision == ConditionalHaulingInstruction.HaulDecision.REQUIREMENT_SATISFIED_NOTHING_MORE_TO_DO) {
         doStop(level, villager, tickTime);
         return;
      } else if (haulDecision == ConditionalHaulingInstruction.HaulDecision.REQUIREMENT_NOT_YET_SATISFIED) {
         Optional<LoadedBuilding> nextBuildingWithStock = findNextBuildingWithStock(villager);
         if (nextBuildingWithStock.isEmpty()) {
            if (haulingInstruction instanceof TransferToBuildingInstruction transferToBuildingInstruction) {
               // try offload whatever we've been able to take
               AggregateItemStack taken = haulingInstruction.countCarriedItems(villager);
               if (taken.hasItems()) {
                  DropOffItemsInstruction dropOffItemsInstruction =
                        new DropOffItemsInstruction(
                              transferToBuildingInstruction.destinationBuilding(),
                              List.of(CivilizedVillager::getLogisticsInventory));
                  villager.getBrain()
                        .setMemory(AIRegistry.MM_DROP_OFF_ITEMS_INSTRUCTION.get(), dropOffItemsInstruction);
                  getStateMachine().queueImmediately(WorkStates.DROPPING_OFF_ITEMS_AT_BUILDING);
               }
            }
            // we cannot continue this task if there are no more buildings to take from
            doStop(level, villager, tickTime);
            return;
         }

         acceptNextTargetBuilding(villager, nextBuildingWithStock.get());
      } else if (haulDecision == ConditionalHaulingInstruction.HaulDecision.REQUIREMENT_SATISFIED_OFFLOAD_ITEMS
            && haulingInstruction instanceof TransferToBuildingInstruction takeToBuildingInstruction) {
         DropOffItemsInstruction dropOffItemsInstruction =
               new DropOffItemsInstruction(
                     takeToBuildingInstruction.destinationBuilding(),
                     List.of(CivilizedVillager::getLogisticsInventory));
         villager.getBrain().setMemory(AIRegistry.MM_DROP_OFF_ITEMS_INSTRUCTION.get(), dropOffItemsInstruction);
         getStateMachine().queueImmediately(WorkStates.DROPPING_OFF_ITEMS_AT_BUILDING);
         doStop(level, villager, tickTime);
      } else
         throw new UnsupportedOperationException(
               "Unsupported hauling decision for hauling instruction '" + haulingInstruction.getClass() + "': "
                     + haulDecision);
   }

   private void acceptNextTargetBuilding(CivilizedVillager villager, LoadedBuilding nextBuildingWithStock) {
      currentSourceBuilding = nextBuildingWithStock;
      List<ItemReservation.Entry> reservationEntries =
            reserveRequiredItems(
                  haulingInstruction.reservationKey(),
                  currentSourceBuilding,
                  haulingInstruction.requirements());
      BlockEntity chest = currentSourceBuilding.anyChest().orElseThrow();
      travelHelper = new MediumDistanceTravelTask(villager, chest.getBlockPos(), 2);

      findSampleItemForActivityDesc(reservationEntries);
   }

   private void findSampleItemForActivityDesc(List<ItemReservation.Entry> reservationEntries) {
      Optional<ContainerItemReference> sampleItem =
            ContainerHelper.findItem(
                  currentSourceBuilding.chests(),
                  i -> reservationEntries.stream().anyMatch(e -> e.filter().test(i)));
      sampleItem.ifPresent(itemSearchResult -> sampleItemName = itemSearchResult.item().getItemName());
   }

   private void eraseMemory(CivilizedVillager villager) {
      villager.getBrain().eraseMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get());
   }

   @Override
   public Component description() {
      if (sampleItemName == null)
         return super.description();

      return Component.translatableWithFallback(
            "villager.behaviour.taking_items_to_inventory.description.with_args",
            "",
            sampleItemName);
   }
}
