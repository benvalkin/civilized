package com.uncreated.civilized.entity.behaviour.worker.beekeeper;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.logistics.hauling.ReservationKey;
import com.uncreated.civilized.core.building.logistics.hauling.instruction.TakeToInventoryInstruction;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.InventoryStockRequirement;
import com.uncreated.civilized.core.building.logistics.hauling.requirement.ToolRequirement;
import com.uncreated.civilized.core.notifications.Notification;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import com.uncreated.civilized.util.ContainerHelper;
import com.uncreated.civilized.util.ContainerItemReference;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Harvests full beehives at a bee farm. The villager needs shears to cut honeycomb, glass bottles to fill with honey,
 * or both, in which case it picks one of the two at random for every hive it harvests.
 */
public class HarvestHoneyAndHoneyComb extends WorkTaskBehaviour {

   private static final int HONEYCOMB_PER_HIVE = 3;
   private static final int WORK_INTERVAL_TICKS = 2 * 20;

   private MediumDistanceTravelTask travelHelper;
   private long lastWorkTime;
   private int workIntervalTicks;
   private @Nullable BlockPos nextFullBeehive;
   private boolean hasBeehives;
   private boolean hasWorkOutputItems;

   private static final ToolRequirement shearsRequirement = new ToolRequirement("shears", i -> i.is(Items.SHEARS));

   private static final InventoryStockRequirement glassBottlesRequirement =
         new InventoryStockRequirement(
               "glass_bottles",
               i -> i.is(Items.GLASS_BOTTLE),
               1,
               4,
               CivilizedVillager::getWorkInputInventory);

   public HarvestHoneyAndHoneyComb() {
      super(WorkStates.HARVESTING_HONEY, true, 120 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      findFullBeehive(level);
      if (hasBeehives)
         resolveMissingWorkBlockNotification();
      else
         notifyMissingWorkBlock(villager, Blocks.BEEHIVE);

      if (nextFullBeehive == null)
         return false;

      InventoryStockRequirement.StockResult carryingShears = shearsRequirement.evaluate(villager);
      InventoryStockRequirement.StockResult carryingGlassBottles = glassBottlesRequirement.evaluate(villager);

      if (!carryingShears.satisfied() && !carryingGlassBottles.satisfied()) {

         String party = reservationPartyKey(villager);

         Optional<TakeToInventoryInstruction> instruction =
               TakeToInventoryInstruction.createIfAnyMetFromSourceBuildings(
                     villager,
                     new ReservationKey(party, "shears_and_honeycomb"),
                     List.of(shearsRequirement, glassBottlesRequirement),
                     findBuildingsInSettlement(true, BuildingTypes.STOREHOUSE, BuildingTypes.TOOLSMITH_HOUSE));
         if (instruction.isPresent()) {
            villager.getBrain().setMemory(AIRegistry.MM_TAKE_ITEMS_INSTRUCTION.get(), instruction.get());
            getStateMachine().queueActionOnce(WorkStates.TAKING_ITEMS_TO_INVENTORY);
            getStateMachine().queueActionOnce(this.getState());
         } else {
            notifyMissingItem(
                  Notification.missingTool(
                        "missing_shears_or_glass_bottles",
                        villager.getInfo(),
                        Component.translatable("notification.worker.tool.shears_or_glass_bottles"),
                        new ItemStack(Items.GLASS_BOTTLE)));
         }
         return false;
      }

      resolveMissingItemNotification();
      return true;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      workIntervalTicks =
            MoodEffects.applyMoodMultiplierToWorkTicks(WORK_INTERVAL_TICKS, villager.getMood().currentMoodLevel());
      travelHelper = new MediumDistanceTravelTask(villager, getWorksite().getBuilding().getBlockPos(), 5);
      hasWorkOutputItems = false;
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);

      villager.getEquipment().stopShowingInMainHand();

      if (hasWorkOutputItems)
         goDropOffWorkOutputAtWorkBuilding(villager);
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long tickTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(tickTime);
         return;
      }

      if (tickTime - lastWorkTime < workIntervalTicks)
         return;

      lastWorkTime = tickTime;

      findFullBeehive(level);
      if (nextFullBeehive == null) {
         doStop(level, villager, tickTime);
         return;
      }

      Optional<ItemStack> shears = findShears(villager);
      Optional<ContainerItemReference> bottle = findGlassBottle(villager);

      if (shears.isEmpty() && bottle.isEmpty()) {
         doStop(level, villager, tickTime);
         return;
      }

      // if villager has both bottles and shears, it's a 50-50 chance to harvest honey or honeycomb, otherwise only the
      // available tool is used to harvest
      boolean harvestHoney = bottle.isPresent() && (shears.isEmpty() || villager.getRandom().nextBoolean());

      villager.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(nextFullBeehive, 0.25f, 2));
      villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(nextFullBeehive));

      if (harvestHoney)
         fillBottleWithHoney(level, villager, bottle.get());
      else
         shearHoneycomb(level, villager, shears.get());

      emptyBeehive(level, nextFullBeehive);
      hasWorkOutputItems = true;
      gainWorkXp(villager, VillagerXpValues.XP_HARVEST_HONEY);
   }

   private void fillBottleWithHoney(ServerLevel level, CivilizedVillager villager, ContainerItemReference bottle) {
      villager.getEquipment().showInMainHand(new ItemStack(Items.GLASS_BOTTLE));
      villager.swingMainHand();
      villager.addWorkExhaustion(1);

      villager.getWorkInputInventory().removeItem(bottle.slot(), 1);
      villager.getWorkOutputInventory().addItem(new ItemStack(Items.HONEY_BOTTLE));
      level.playSound(null, nextFullBeehive, SoundEvents.BOTTLE_FILL, villager.getSoundSource(), 1.0F, 1.0F);
   }

   private void shearHoneycomb(ServerLevel level, CivilizedVillager villager, ItemStack shears) {
      villager.getEquipment().showInMainHand(shears);
      villager.swingMainHand();
      villager.addWorkExhaustion(1);

      villager.getWorkOutputInventory().addItem(new ItemStack(Items.HONEYCOMB, HONEYCOMB_PER_HIVE));
      level.playSound(null, nextFullBeehive, SoundEvents.BEEHIVE_SHEAR, villager.getSoundSource(), 1.0F, 1.0F);
      villager.damageMainHandTool();
   }

   private void emptyBeehive(ServerLevel level, BlockPos beehive) {
      BlockState state = level.getBlockState(beehive);
      level.setBlockAndUpdate(beehive, state.setValue(BeehiveBlock.HONEY_LEVEL, 0));
   }

   private Optional<ItemStack> findShears(CivilizedVillager villager) {
      return ContainerHelper.findItem(villager.getWorkInputInventory(), i -> i.getItem() instanceof ShearsItem)
            .map(ContainerItemReference::item);
   }

   private Optional<ContainerItemReference> findGlassBottle(CivilizedVillager villager) {
      return ContainerHelper.findItem(villager.getWorkInputInventory(), i -> i.is(Items.GLASS_BOTTLE));
   }

   private void findFullBeehive(ServerLevel level) {
      nextFullBeehive = null;
      hasBeehives = false;

      getWorksite().getBuilding().getBounds().traverseBlocksWithin(traversal -> {
         BlockPos pos = traversal.getCurrentBlockPos();
         BlockState state = level.getBlockState(pos);
         if (!(state.getBlock() instanceof BeehiveBlock))
            return;

         hasBeehives = true;
         if (state.getValue(BeehiveBlock.HONEY_LEVEL) < BeehiveBlock.MAX_HONEY_LEVELS)
            return;

         nextFullBeehive = pos.immutable();
         traversal.terminate();
      });
   }
}
