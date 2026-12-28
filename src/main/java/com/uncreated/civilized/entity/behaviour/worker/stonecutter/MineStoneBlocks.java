package com.uncreated.civilized.entity.behaviour.worker.stonecutter;

import static net.neoforged.neoforge.common.Tags.Blocks.*;

import java.util.Optional;

import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.chunk.LevelChunk;

public class MineStoneBlocks extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   /**
    * Mine up to this many blocks below the quarry worksite's position.
    */
   public static final int MINING_DEPTH_BELOW_QUARRY_POS = 10;
   private long lastWorkTime;
   private static final int HITS_PER_BLOCK = 6;
   private int hitIntervalTicks;
   private MediumDistanceTravelTask travelHelper;

   private boolean mineBlocks = false;
   private ItemStack handHeld;

   private static final ToolRequirement PICKAXE_REQUIREMENT =
         new ToolRequirement("pickaxe", i -> i.is(ItemTags.PICKAXES), Blocks.STONE);

   public MineStoneBlocks() {
      super(WorkStates.MINING_STONE, true, 90 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      InventoryStockRequirement.StockResult carrying = PICKAXE_REQUIREMENT.evaluate(villager);
      if (!carrying.satisfied()) {
         String party = reservationPartyKey(villager);
         Optional<TakeToInventoryInstruction> instruction =
               TakeToInventoryInstruction.createIfMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, PICKAXE_REQUIREMENT.key()),
                     PICKAXE_REQUIREMENT,
                     findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE, BuildingTypes.TOOLSMITH_HOUSE));
         if (instruction.isPresent()) {
            villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
            getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            getStateMachine().queueActionOnce(this.getState());
         } else {
            notifyMissingItem(
                  Notification.missingTool(
                        "missing_pickaxe",
                        villager.getInfo(),
                        Component.translatable("notification.worker.tool.pickaxe"),
                        new ItemStack(Items.IRON_PICKAXE)));
         }
         return false;
      }

      resolveMissingItemNotification();
      this.handHeld = carrying.stock().getItemStacks().getFirst();

      return true;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      int miningLevel = villager.getInfo().getSkills().getLevel(VillagerSkill.MINING);
      int blocksPerDay = SkillEffects.getAttemptedBlocksQuarriedPerDay(miningLevel, handHeld);
      hitIntervalTicks = SkillEffects.convertToTicks(blocksPerDay) / HITS_PER_BLOCK;
      hitIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(hitIntervalTicks, villager.getMood().currentMoodLevel());
      mineBlocks = false;
      travelHelper = new MediumDistanceTravelTask(villager, getWorksite().getBuilding().getBlockPos(), 2);
      villager.getEquipment().showInMainHand(handHeld);
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);

      villager.getEquipment().stopShowingInMainHand();

      if (mineBlocks)
         goDropOffWorkOutputAtWorkBuilding(villager);
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager villager, long gameTime) {
      return !handHeld.isEmpty()
            && villager.getBrain().checkMemory(MemoryModuleType.JOB_SITE, MemoryStatus.VALUE_PRESENT);
   }

   private int toolHits = 0;

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      if (gameTime - lastWorkTime >= hitIntervalTicks) {
         lastWorkTime = gameTime;
         toolHits++;

         if (toolHits >= HITS_PER_BLOCK) {
            toolHits = 0;

            mineNextBlock(level, villager);
         }

         villager.addWorkExhaustion(0.5f);
         villager.swingMainHand();
      }
   }

   private void mineNextBlock(ServerLevel level, CivilizedVillager villager) {
      LevelChunk chunk = level.getChunkAt(getWorksite().getBuilding().getBlockPos());

      int maxY = getWorksite().getBuilding().getBlockPos().getY();
      int minY = Math.max(maxY - MINING_DEPTH_BELOW_QUARRY_POS, chunk.getMinY());
      ChunkPos chunkPos = chunk.getPos();
      BlockPos sample =
            new BlockPos(
                  villager.getRandom().nextInt(chunkPos.getMinBlockX(), chunkPos.getMaxBlockX() + 1),
                  villager.getRandom().nextInt(minY, maxY + 1),
                  villager.getRandom().nextInt(chunkPos.getMinBlockZ(), chunkPos.getMaxBlockZ() + 1));

      if (isQuarryBlock(level, sample))
         mineBlock(sample, villager, level);
   }

   private boolean isQuarryBlock(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);

      // ores, storage blocks and obsidian could potentially be picked up by the following checks, so we ignore them
      // early
      if (state.is(ORES) || state.is(STORAGE_BLOCKS) || state.is(OBSIDIANS) || state.hasBlockEntity())
         return false;

      if (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(STONES))
         return true;

      if (state.is(SANDS) || state.is(GRAVELS) || state.is(Blocks.CLAY) || state.is(Blocks.MUD))
         return true; // dirt is not mined due it being too common

      return state.instrument() == NoteBlockInstrument.BASEDRUM && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
            && state.isCollisionShapeFullBlock(level, pos);
   }

   private void mineBlock(BlockPos toMine, CivilizedVillager villager, ServerLevel level) {
      BlockState blockState = level.getBlockState(toMine);

      for (ItemStack drop : Block.getDrops(blockState, level, toMine, null, villager, handHeld)) {
         villager.getInventory().addItem(drop);
         mineBlocks = true;
      }
      villager.damageMainHandTool();
      gainWorkXp(villager, VillagerXpValues.XP_MINE_STONE);
   }
}
