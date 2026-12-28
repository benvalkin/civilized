package com.uncreated.civilized.entity.behaviour.worker.woodcutter;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import org.slf4j.Logger;
import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TakeToInventoryInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.core.building.state.GroveState;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ReplantSaplings extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   private long lastWorkTime;
   private int plantIntervalTicks;
   private final List<BlockPos> validPlantingBlocks = Lists.newArrayList();
   private MediumDistanceTravelTask travelHelper;
   private Predicate<ItemStack> saplingFilter;

   public ReplantSaplings() {
      super(WorkStates.REPLANT_SAPLINGS, true, 60 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      findValidPlantingBlocks(level);
      if (validPlantingBlocks.isEmpty())
         return false;

      GroveState groveState = (GroveState) getWorksite().getBuilding().getState();
      saplingFilter = groveState::isCorrectSapling;

      InventoryStockRequirement.StockResult carrying = groveState.getSaplingRequirement().evaluate(villager);
      if (!carrying.satisfied()) {
         String party = reservationPartyKey(villager);
         Optional<TakeToInventoryInstruction> instruction =
               TakeToInventoryInstruction.createIfMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, groveState.getSaplingRequirement().key()),
                     groveState.getSaplingRequirement(),
                     findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE));
         if (instruction.isPresent()) {
            villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
            getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            getStateMachine().queueActionOnce(this.getState());
         } else {
            notifyMissingItem(missingSaplingsNotification(villager, groveState));
         }
         return false;
      }

      resolveMissingItemNotification();

      return true;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      int farmingLevel = villager.getInfo().getSkills().getLevel(VillagerSkill.FARMING);
      int saplingsPerDay = SkillEffects.getSaplingsPlantedPerDay(farmingLevel);
      plantIntervalTicks = SkillEffects.convertToTicks(saplingsPerDay);
      plantIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(plantIntervalTicks, villager.getMood().currentMoodLevel());
      travelHelper = new MediumDistanceTravelTask(villager, getWorksite().getBuilding().getBlockPos(), 8);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      if (travelHelper.isJourneySuccessful())
         pickUpDroppedItemsAtWorksite(level, villager);
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager entity, long gameTime) {

      if (entity.getBrain().getMemory(MemoryModuleType.JOB_SITE).isEmpty()) {
         return false;
      } else if (validPlantingBlocks.isEmpty()) {
         return false;
      }

      return true;
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      if (gameTime - lastWorkTime >= plantIntervalTicks) {

         lastWorkTime = gameTime;

         findValidPlantingBlocks(level);

         Optional<BlockPos> blockPos = validPlantingBlocks.stream().findFirst();
         if (blockPos.isEmpty())
            return;

         BlockPos pos = blockPos.get();

         villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 0.25f, 3));
         villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));

         Optional<ItemStack> saplingStack = getSaplingsInInventory(villager);
         if (saplingStack.isEmpty()) {
            doStop(level, villager, gameTime);
            return;
         }

         villager.swingMainHand();
         villager.addWorkExhaustion(1);

         SaplingBlock saplingBlock = (SaplingBlock) Block.byItem(saplingStack.get().getItem());

         level.setBlockAndUpdate(pos, saplingBlock.defaultBlockState());
         villager.playSound(SoundEvents.CROP_BREAK, 1.0f, 1.0f);

         villager.getWorkInputInventory().removeItemType(saplingStack.get().getItem(), 1);
         gainWorkXp(villager, VillagerXpValues.XP_REPLANT_CROP_OR_SAPLING);
      }
   }

   private void findValidPlantingBlocks(ServerLevel serverLevel) {

      Building worksite = getWorksite().getBuilding();
      BlockPos.MutableBlockPos current = worksite.getBlockPos().mutable();
      validPlantingBlocks.clear();

      BlockPos lowerCorner = worksite.getBounds().getLowerCorner();
      BlockPos upperCorner = worksite.getBounds().getUpperCorner();

      int plantingXZMargin = 3;
      for (int x = lowerCorner.getX() + plantingXZMargin; x <= upperCorner.getX() - plantingXZMargin; x++) {
         for (int z = lowerCorner.getZ() + plantingXZMargin; z <= upperCorner.getZ() - plantingXZMargin; z++) {
            for (int y = lowerCorner.getY(); y <= upperCorner.getY(); y++) {
               current.set(x, y, z);

               BlockState currentState = serverLevel.getBlockState(current);
               if (isValidPlantingBlock(currentState)) {
                  BlockPos above = current.move(Direction.UP);
                  BlockState aboveState = serverLevel.getBlockState(above);
                  if (!aboveState.isEmpty())
                     continue;

                  validPlantingBlocks.add(above);
                  return;
               }
            }
         }
      }
   }

   private boolean isValidPlantingBlock(BlockState blockState) {
      return blockState.tags().anyMatch(t -> t.equals(BlockTags.DIRT));
   }

   private Optional<ItemStack> getSaplingsInInventory(CivilizedVillager villager) {
      return villager.getWorkInputInventory().getItems().stream().filter(saplingFilter).findFirst();
   }

   private static Notification.NotificationBuilder missingSaplingsNotification(
         CivilizedVillager villager,
         GroveState groveState) {
      // the grove's chosen sapling, or saplings in general if it doesn't have one
      ItemStack sapling = groveState.getSapling();
      if (sapling.isEmpty())
         return Notification.missingItem(
               "missing_saplings",
               villager.getInfo(),
               Component.translatable("notification.worker.item.saplings"),
               new ItemStack(Items.OAK_SAPLING));

      return Notification.missingItem("missing_saplings", villager.getInfo(), sapling.getHoverName(), sapling);
   }
}
