package com.uncreated.civilized.entity.behaviour.worker.woodcutter;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TakeToInventoryInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.ToolRequirement;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class CutDownTrees extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   private long lastWorkTime;
   private final List<BlockPos> logsToHarvest = Lists.newArrayList();
   private final List<BlockPos> leavesToHarvest = Lists.newArrayList();
   private MediumDistanceTravelTask travelHelper;

   private static final int HITS_PER_LOG = 7;
   private static final int HITS_PER_LEAF = 2;
   private int hitIntervalTicks;
   private ItemStack handHeld;

   private static final ToolRequirement AXE_REQUIREMENT =
         new ToolRequirement("axe", i -> i.is(ItemTags.AXES), Blocks.OAK_LOG);

   public CutDownTrees() {
      super(WorkStates.CUTTING_DOWN_TREES, true, 120 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      InventoryStockRequirement.StockResult carrying = AXE_REQUIREMENT.evaluate(villager);
      if (!carrying.satisfied()) {
         String party = reservationPartyKey(villager);
         Optional<TakeToInventoryInstruction> instruction =
               TakeToInventoryInstruction.createIfMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, AXE_REQUIREMENT.key()),
                     AXE_REQUIREMENT,
                     findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE, BuildingTypes.TOOLSMITH_HOUSE));
         if (instruction.isPresent()) {
            villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
            getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            getStateMachine().queueActionOnce(this.getState());
         } else {
            notifyMissingItem(
                  Notification.missingTool(
                        "missing_axe",
                        villager.getInfo(),
                        Component.translatable("notification.worker.tool.axe"),
                        new ItemStack(Items.IRON_AXE)));
         }
         return false;
      }

      resolveMissingItemNotification();
      this.handHeld = carrying.stock().getItemStacks().getFirst();

      findBlocksToHarvest(level);
      return !logsToHarvest.isEmpty(); // only start when there are logs to harvest (not leaves)
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      int farmingLevel = villager.getInfo().getSkills().getLevel(VillagerSkill.FARMING);
      int logsPerDay = SkillEffects.getLogsHarvestedPerDay(farmingLevel, handHeld);
      hitIntervalTicks = SkillEffects.convertToTicks(logsPerDay) / HITS_PER_LOG;
      hitIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(hitIntervalTicks, villager.getMood().currentMoodLevel());
      travelHelper = new MediumDistanceTravelTask(villager, getWorksite().getBuilding().getBlockPos(), 8);
      villager.getEquipment().showInMainHand(handHeld);
      hasWood = false;
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getEquipment().stopShowingInMainHand();

      if (travelHelper.isJourneySuccessful())
         pickUpDroppedItemsAtWorksite(level, villager);

      if (hasWood)
         goDropOffWorkOutputAtWorkBuilding(villager);
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager entity, long gameTime) {

      Optional<GlobalPos> optional = entity.getBrain().getMemory(MemoryModuleType.JOB_SITE);
      if (optional.isEmpty()) {
         return false;
      } else if (handHeld.isEmpty()) {
         return false;
      } else if (logsToHarvest.isEmpty() && leavesToHarvest.isEmpty()) {
         return false;
      }

      return true;
   }

   private int toolHits = 0;
   private boolean hasWood;

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long tickTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(tickTime);
         return;
      }

      if (tickTime - lastWorkTime >= hitIntervalTicks) {

         lastWorkTime = tickTime;

         findBlocksToHarvest(level);

         Optional<BlockPos> blockPos = logsToHarvest.stream().findFirst();
         if (blockPos.isEmpty())
            blockPos = leavesToHarvest.stream().findFirst();
         if (blockPos.isEmpty())
            return;

         BlockPos pos = blockPos.get();

         villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 0.25f, 3));
         villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(pos));

         toolHits++;
         villager.swingMainHand();
         villager.addWorkExhaustion(1);

         BlockState blockState = level.getBlockState(pos);
         boolean isLog = blockState.tags().anyMatch(t -> t.equals(BlockTags.LOGS));
         int requiredToolHits = isLog ? HITS_PER_LOG : HITS_PER_LEAF;

         if (toolHits >= requiredToolHits) {
            List<ItemStack> drops = Block.getDrops(blockState, level, pos, null);
            drops.forEach(i -> villager.getInventory().addItem(i));

            level.destroyBlock(pos, false);
            villager.damageMainHandTool();
            toolHits = 0;
            // clearing leaves doesn't give XP
            if (isLog)
               gainWorkXp(villager, VillagerXpValues.XP_CHOP_WOOD);

            hasWood = true;
         }
      }
   }

   private void findBlocksToHarvest(ServerLevel serverLevel) {
      Building worksite = getWorksite().getBuilding();
      BlockPos.MutableBlockPos current = worksite.getBlockPos().mutable();
      logsToHarvest.clear();
      leavesToHarvest.clear();

      BlockPos lowerCorner = worksite.getBounds().getLowerCorner();
      BlockPos upperCorner = worksite.getBounds().getUpperCorner();
      int yStart = worksite.getBounds().getCenter().getY() - 2;
      int yEnd = worksite.getBounds().getCenter().getY() + 40;

      for (int x = lowerCorner.getX(); x <= upperCorner.getX(); x++) {
         for (int z = lowerCorner.getZ(); z <= upperCorner.getZ(); z++) {
            for (int y = yStart; y <= yEnd; y++) {
               current.set(x, y, z);

               BlockState block = serverLevel.getBlockState(current);
               if (isLog(block)) {
                  logsToHarvest.add(current.immutable());
               } else if (isLeaves(block)) {
                  leavesToHarvest.add(current.immutable());
               }

               if (serverLevel.canSeeSky(current))
                  break;
            }
         }
      }
   }

   private boolean isLog(BlockState blockState) {
      return blockState.tags().anyMatch(t -> t.equals(BlockTags.LOGS));
   }

   private boolean isLeaves(BlockState blockState) {
      return blockState.tags().anyMatch(t -> t.equals(BlockTags.LEAVES));
   }
}
