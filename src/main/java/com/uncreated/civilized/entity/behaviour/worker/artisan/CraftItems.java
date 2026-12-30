package com.uncreated.civilized.entity.behaviour.worker.artisan;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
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
import com.uncreated.civilized.core.building.production.lines.crafting.CraftingMachine;
import com.uncreated.civilized.core.building.production.lines.crafting.CraftingOrder;
import com.uncreated.civilized.core.notifications.Delay;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.notifications.NotificationService;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.Cooldowns;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.item.quality.ItemQuality;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import com.uncreated.civilized.neoforge.registration.attachments.MyDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;

public class CraftItems extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   public static final int WORKHITS_FOR_TOOL = 12;
   private long lastWorkTime;
   private BlockPos workBlock;
   private MediumDistanceTravelTask travelHelper;

   int workSpeedMultiplier = 2;
   private CraftingMachine craftingMachine;
   @Nullable
   private Notification missingIngredientsNotification;

   public CraftItems() {
      super(WorkStates.CRAFTING_ITEMS, true, 90 * 20, 10 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      workBlock = null; // it may have been removed since the last time
      Building worksite = getWorksite().getBuilding();
      worksite.getBounds().traverseBlocksWithin(traversal -> {
         BlockState blockState = level.getBlockState(traversal.getCurrentBlockPos());

         if (blockState.getBlock() instanceof CraftingTableBlock) {
            workBlock = traversal.getCurrentBlockPos();
            traversal.terminate();
         }

         if (level.canSeeSky(traversal.getCurrentBlockPos()))
            traversal.skipToNextXZ();
      });

      if (!(getWorksite().getBehaviour() instanceof ArtisanHouseBehaviour behaviour))
         return false;

      craftingMachine = behaviour.getRecipeProductionSystem().getMachine(CraftingMachine.class);

      if (workBlock == null && !craftingMachine.getOrders().isEmpty())
         notifyMissingWorkBlock(villager, Blocks.CRAFTING_TABLE);
      else
         resolveMissingWorkBlockNotification();

      if (workBlock == null)
         return false;

      List<Container> ingredientChests = collectContainers(List.of(getWorksite()));
      List<Container> outputChests = collectContainers(findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE));

      if (craftingMachine.tryAdvanceToProcessableOrder(ingredientChests, outputChests).isEmpty()) {
         // there is a bill that should be produced right now

         // we cannot produce anything at the moment, so we should try import ingredients
         Set<BuildingType> additionalSuppliers = getWorksite().getBuilding().getBuildingType().maySupplyFrom().get();
         List<LoadedBuilding> ingredientImportBuildings = findBuildingsInSettlement(b -> {
            BuildingType buildingType = b.getBuilding().getBuildingType();
            return buildingType.is(BuildingTypes.STOREHOUSE) || additionalSuppliers.contains(buildingType);
         });

         if (getBehaviourCooldowns().hasCooldown(Cooldowns.AWAITING_DELIVERY, level.getGameTime()))
            return false; // the spouse is still bringing ingredients over, we can wait a while before trying to
                          // reattempt the delivery

         List<BuildingStockRequirement> allRecipeStockRequirements =
               createIngredientsRequirementsForAllRecipes(outputChests);

         // ensure that no-one can take away ingredients from this building, including this villager when taking items
         // for other activities (e.g. offloading home items at the storehouse)
         reserveRequiredItems(villager, "crafting_production", getWorksite(), allRecipeStockRequirements);

         String party = reservationPartyKey(villager);

         Optional<TransferToBuildingInstruction> fetchIngredients =
               TransferToBuildingInstruction.createIfAnyMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, "crafting_ingredients"),
                     allRecipeStockRequirements,
                     getWorksite(),
                     ingredientImportBuildings);
         if (fetchIngredients.isPresent()) {
            boolean delegated = tryDelegateToSpouse(villager, (hauler, haulerStateMachine) -> {
               hauler.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), fetchIngredients.get());
               haulerStateMachine.queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            });

            if (delegated)
               // start waiting for the delivery (do not try to delegate again as the items should arrive soon)
               getBehaviourCooldowns()
                     .startCooldown(Cooldowns.AWAITING_DELIVERY, AWAITING_DELIVERY_DURATION, level.getGameTime());
            else
               getStateMachine().queueActionOnce(this.getState());
         } else if (craftingMachine.someActiveBillsAreMissingIngredients() && !allRecipeStockRequirements.isEmpty()) {
            // there are requirements for bills that we aren't able to fetch from anywhere at the moment
            int randomIndex = villager.getRandom().nextInt(craftingMachine.getUnableToStartRecipes().size());
            ItemStack icon = craftingMachine.getUnableToStartRecipes().get(randomIndex);
            missingIngredientsNotification =
                  Notification.missingIngredients("missing_crafting_ingredients", villager.getInfo(), icon.getItem())
                        .build();
            NotificationService.INSTANCE.sendNotification(
                  missingIngredientsNotification,
                  Delay.of(Duration.of(3, ChronoUnit.MINUTES), p -> villager.getBrain().isActive(Activity.WORK)));
         }

         return false;
      }

      NotificationService.INSTANCE.resolveNotification(missingIngredientsNotification);

      return true;
   }

   private @NotNull List<BuildingStockRequirement> createIngredientsRequirementsForAllRecipes(
         List<Container> outputChests) {
      List<BuildingStockRequirement> allRecipeStockRequirements = new ArrayList<>();
      for (CraftingOrder productionOrder : craftingMachine.getOrders()) {

         int finalProductDeficit = productionOrder.calculateFinalProductDeficit(outputChests);
         if (finalProductDeficit <= 0)
            // there is no reason to transport ingredients for bills that are already satisfied
            continue;

         List<BuildingStockRequirement> craftingIngredientsRequirements =
               productionOrder.createStandardIngredientRequirements(0, finalProductDeficit);

         allRecipeStockRequirements.addAll(craftingIngredientsRequirements);
      }
      return allRecipeStockRequirements;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      travelHelper = new MediumDistanceTravelTask(villager, workBlock, 2);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getEquipment().stopShowingInMainHand();

      // finishing crafting items does not immediately tell the villager go drop off items in the storehouse
      dumpInventoryToChests(villager.getWorkOutputInventory(), getWorksite().chests());
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager villager, long gameTime) {
      return villager.getBrain().checkMemory(MemoryModuleType.JOB_SITE, MemoryStatus.VALUE_PRESENT);
   }

   private int applyWorkSpeedMultiplier(CivilizedVillager villager, int baseWorkTicks) {
      int modifiedWorkTicks = baseWorkTicks / workSpeedMultiplier;
      return MoodEffects.applyMoodMultiplierToWorkTicks(modifiedWorkTicks, villager.getMood().currentMoodLevel());
   }

   private void applyRandomItemQuality(CivilizedVillager villager, ItemStack craftedItem) {
      VillagerSkill skill = villager.getInfo().getOccupation().relevantSkill();
      if (skill == null)
         return;

      int level = villager.getInfo().getSkills().getLevel(skill);
      ItemQuality quality = SkillEffects.rollItemQuality(level, villager.getRandom());
      if (quality != ItemQuality.NORMAL) // normal quality is never actually added as a data component to the item
         craftedItem.set(MyDataComponents.ITEM_QUALITY, quality);
   }

   private Integer workHitsLeft;

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      if (gameTime - lastWorkTime > applyWorkSpeedMultiplier(villager, 30)) {

         lastWorkTime = gameTime;

         List<Container> worksiteChests = getWorksite().chests();
         List<Container> storehouseChests =
               findStorehouse(getSettlement()).map(LoadedBuilding::chests).orElse(List.of());
         List<Container> storehouseAndWorksiteChests =
               Stream.concat(worksiteChests.stream(), storehouseChests.stream()).toList();

         Optional<PendingProduction> nextOrder =
               craftingMachine.tryAdvanceToProcessableOrder(worksiteChests, storehouseAndWorksiteChests);
         if (nextOrder.isEmpty()) {
            // nothing more to craft
            doStop(level, villager, gameTime);
            return;
         }

         PendingProductionOutput pendingOutput = nextOrder.get().output();
         ItemStack resultItem = pendingOutput.assembledRecipe().resultItem();
         if (!villager.getWorkOutputInventory().canAddItem(resultItem)) {
            // cannot craft recipe because villager's inventory is full
            doStop(level, villager, gameTime);
            return;
         }

         boolean isTool = resultItem.isDamageableItem();

         if (workHitsLeft == null)
            workHitsLeft = isTool ? WORKHITS_FOR_TOOL : 1;

         if (workHitsLeft > 0) {
            workHitsLeft--;
            return;
         }

         workHitsLeft += isTool ? WORKHITS_FOR_TOOL : 1;

         // tools, weapons and armour take more skill to make than other items

         if (isTool)
            applyRandomItemQuality(villager, resultItem);

         villager.getWorkOutputInventory().addItem(resultItem);
         pendingOutput.consumeIngredients(pendingOutput.getConsumableIngredients());
         int xp = isTool ? VillagerXpValues.XP_SMITH_TOOL : VillagerXpValues.XP_CRAFT_ITEM;
         gainWorkXp(villager, xp);

         craftingMachine.consumeToken();

         villager.swingMainHand();
         villager.addWorkExhaustion(1);
         villager.getEquipment().showInMainHand(resultItem.copyWithCount(1));
         villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(workBlock));
      }
   }
}
