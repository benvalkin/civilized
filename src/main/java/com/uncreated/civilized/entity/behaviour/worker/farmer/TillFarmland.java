package com.uncreated.civilized.entity.behaviour.worker.farmer;

import java.util.List;

import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.core.building.util.CropFarmPlotUtil;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.core.villagerinfo.skills.SkillEffects;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public class TillFarmland extends WorkTaskBehaviour {

   private long lastWorkTime;
   private int tillIntervalTicks;
   private int maxPlots;
   private MediumDistanceTravelTask travelHelper;
   private ItemStack hoe;

   public TillFarmland() {
      super(WorkStates.TILLING_FARMLAND, true, 120 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      // HarvestCrops is always attempted first, and already fetches a hoe or notifies the player if there isn't one
      InventoryStockRequirement.StockResult carrying = HarvestCrops.HOE_REQUIREMENT.evaluate(villager);
      if (!carrying.satisfied())
         return false;

      hoe = carrying.stock().getItemStacks().getFirst();
      maxPlots = SkillEffects.getMaxAllowedCrops(getFarmingLevel(villager));
      return !findTillableBlocks(level).isEmpty();
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      int blocksPerDay = SkillEffects.getBlocksTilledPerDay(getFarmingLevel(villager), hoe);
      tillIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(
                  SkillEffects.convertToTicks(blocksPerDay),
                  villager.getMood().currentMoodLevel());
      travelHelper = new MediumDistanceTravelTask(villager, getWorksite().getBuilding().getBlockPos(), 5);
      villager.getEquipment().showInMainHand(hoe);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getEquipment().stopShowingInMainHand();
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager villager, long gameTime) {
      return !hoe.isEmpty();
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      if (gameTime - lastWorkTime < tillIntervalTicks)
         return;

      lastWorkTime = gameTime;

      List<BlockPos> tillable = findTillableBlocks(level);
      if (tillable.isEmpty()) {
         doStop(level, villager, gameTime);
         return;
      }

      BlockPos pos = tillable.getFirst();
      villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos.above(), 0.25f, 1));
      villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));

      villager.swingMainHand();
      villager.addWorkExhaustion(1);
      level.setBlockAndUpdate(pos, Blocks.FARMLAND.defaultBlockState());
      villager.playSound(SoundEvents.HOE_TILL.value(), 1.0f, 1.0f);
      villager.damageMainHandTool();
      gainWorkXp(villager, VillagerXpValues.XP_TILL_FARMLAND);
   }

   private List<BlockPos> findTillableBlocks(ServerLevel level) {
      return CropFarmPlotUtil.findTillableBlocks(getWorksite().getBuilding(), level, maxPlots);
   }

   private static int getFarmingLevel(CivilizedVillager villager) {
      return villager.getInfo().getSkills().getLevel(VillagerSkill.FARMING);
   }
}
