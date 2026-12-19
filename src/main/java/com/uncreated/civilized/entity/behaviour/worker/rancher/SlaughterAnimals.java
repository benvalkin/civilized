package com.uncreated.civilized.entity.behaviour.worker.rancher;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.uncreated.civilized.core.villagerinfo.skills.MoodEffects;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;
import com.uncreated.civilized.entity.data.VillagerXpValues;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

public class SlaughterAnimals<T extends Animal> extends WorkTaskBehaviour {
   public static final Logger LOGGER = LogUtils.getLogger();
   private static final int WORK_INTERVAL_TICKS = 3 * 20;
   private long lastWorkTime;
   private int workIntervalTicks;
   private MediumDistanceTravelTask travelHelper;

   public SlaughterAnimals() {
      super(WorkStates.SLAUGHTERING_ANIMALS, true, 120 * 20, 30 * 20);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!super.checkExtraStartConditions(level, villager))
         return false;

      if (!getWorksite().getBuilding().getBuildingType().shouldSlaughterAnimals())
         return false;

      killableAnimals = getKillableAdultAnimals(level);
      if (killableAnimals.size() <= 4)
         return false;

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

      killedAnimals = false;
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);

      if (travelHelper.isJourneySuccessful())
         pickUpDroppedItemsAtWorksite(level, villager);

      if (killedAnimals)
         goDropOffWorkOutputAtWorkBuilding(villager);
   }

   private boolean killedAnimals;

   private List<Animal> killableAnimals;

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {

      if (!travelHelper.isJourneySuccessful()) {
         travelHelper.walkToPoi(gameTime);
         return;
      }

      if (gameTime - lastWorkTime > workIntervalTicks) {

         lastWorkTime = gameTime;

         killableAnimals = getKillableAdultAnimals(level);
         if (killableAnimals.size() <= 4) {
            doStop(level, villager, gameTime);
            return;
         }

         villager.swing(InteractionHand.MAIN_HAND, true);
         villager.addWorkExhaustion(1);

         Animal toKill = killableAnimals.getFirst();

         toKill.kill(level);
         gainWorkXp(villager, VillagerXpValues.XP_SLAUGHTER_ANIMAL);

         List<ItemEntity> droppedItems =
               level.getEntitiesOfClass(
                     ItemEntity.class,
                     getWorksite().getBuilding().getBounds().getEncapsulatingAABB());
         droppedItems.forEach(i -> {
            villager.getWorkOutputInventory().addItem(i.getItem());
            i.remove(Entity.RemovalReason.KILLED);
         });

         killedAnimals = true;

      }
   }

   protected List<Animal> getKillableAdultAnimals(ServerLevel level) {
      Class<? extends Animal> animalFarmMobType = getWorksite().getBuilding().getBuildingType().animalFarmMobType();
      Objects.requireNonNull(animalFarmMobType, "worksite is expected to be an animal farm");

      return level.getEntitiesOfClass(
            Animal.class,
            getWorksite().getBuilding().getBounds().getEncapsulatingAABB(),
            a -> !a.isBaby() && animalFarmMobType.isInstance(a) && !a.isInLove());
   }
}
