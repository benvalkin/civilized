package com.uncreated.civilized.entity.behaviour.worker.farmer;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TakeToInventoryInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.core.building.state.CropFarmState;
import com.uncreated.civilized.core.building.util.CropFarmPlotUtil;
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
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;

public class PlantCrops extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   private long lastWorkTime;
   private int plantIntervalTicks;
   private final List<BlockPos> emptyFarmland = Lists.newArrayList();
   private MediumDistanceTravelTask travelHelper;
   private InventoryStockRequirement seedRequirement;

   public PlantCrops() {
      super(WorkStates.PLANTING_CROPS, true, 120 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      findFarmland(level, villager);

      if (emptyFarmland.isEmpty())
         return false;

      seedRequirement = ((CropFarmState) getWorksite().getBuilding().getState()).getSeedRequirement();
      if (!seedRequirement.evaluate(villager).satisfied()) {
         Optional<TakeToInventoryInstruction> instruction =
               TakeToInventoryInstruction.createIfMetFromSourceBuildings(
                     villager,
                     new ReservationKey(reservationPartyKey(villager), seedRequirement.key()),
                     seedRequirement,
                     findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE));
         if (instruction.isPresent()) {
            villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
            getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            getStateMachine().queueActionOnce(this.getState());
         } else {
            notifyMissingItem(
                  Notification.missingItem(
                        "missing_seeds",
                        villager.getInfo(),
                        Component.translatable("notification.worker.item.seeds"),
                        new ItemStack(Items.WHEAT_SEEDS)));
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
      int cropsPerDay = SkillEffects.getCropsPlantedPerDay(farmingLevel);
      plantIntervalTicks = SkillEffects.convertToTicks(cropsPerDay);
      plantIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(plantIntervalTicks, villager.getMood().currentMoodLevel());
      travelHelper = new MediumDistanceTravelTask(villager, getWorksite().getBuilding().getBlockPos(), 5);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager entity, long gameTime) {
      super.stop(level, entity, gameTime);
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager entity, long gameTime) {

      Optional<GlobalPos> optional = entity.getBrain().getMemory(MemoryModuleType.JOB_SITE);
      if (optional.isEmpty()) {
         return false;
      } else if (emptyFarmland.isEmpty()) {
         return false;
      }

      return true;
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long tickTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(tickTime);
         return;
      }

      if (tickTime - lastWorkTime >= plantIntervalTicks) {

         lastWorkTime = tickTime;

         findFarmland(level, villager);

         if (!emptyFarmland.isEmpty()) {
            BlockPos cropPos = emptyFarmland.getFirst();

            villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(cropPos, 0.25f, 1));
            villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(cropPos));

            Optional<ItemStack> seeds = findSeedsInInventory(villager);
            if (seeds.isEmpty()) {
               // starting again will fetch more
               doStop(level, villager, tickTime);
               return;
            }

            CropBlock cropBlock = (CropBlock) Block.byItem(seeds.get().getItem());
            level.setBlockAndUpdate(cropPos, cropBlock.getStateForAge(0));
            seeds.get().shrink(1);
            villager.playSound(SoundEvents.CROP_BREAK, 1.0f, 1.0f);
            gainWorkXp(villager, VillagerXpValues.XP_REPLANT_CROP_OR_SAPLING);
         }
      }
   }

   private Optional<ItemStack> findSeedsInInventory(CivilizedVillager villager) {
      for (ItemStack stack : villager.getWorkInputInventory().getItems()) {
         if (seedRequirement.filter().test(stack))
            return Optional.of(stack);
      }

      return Optional.empty();
   }

   private void findFarmland(ServerLevel level, CivilizedVillager villager) {
      emptyFarmland.clear();

      int farmingLevel = villager.getInfo().getSkills().getLevel(VillagerSkill.FARMING);
      int maxPlots = SkillEffects.getMaxAllowedCrops(farmingLevel);
      for (BlockPos plot : CropFarmPlotUtil.findReplantablePlots(getWorksite().getBuilding(), level, maxPlots)) {
         if (level.getBlockState(plot.above()).isEmpty())
            emptyFarmland.add(plot.above());
      }
   }
}
