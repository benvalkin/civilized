package com.uncreated.civilized.entity.behaviour;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkills;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;

/**
 * Children follow adult worker villagers around and again XP from watching them work.
 */
public class ObserveWork extends StatefulBehaviour {

   private static final int MIN_DURATION_TICKS = 2 * 60 * 20;
   private static final int MAX_DURATION_TICKS = 4 * 60 * 20;
   private static final Duration COOLDOWN_AFTER_FAILED_JOURNEY = Duration.ofSeconds(30);

   /** How often a child sticks to a skill they've already started learning. */
   private static final float CONTINUE_LEARNING_CHANCE = 0.5f;

   private static final int CLOSE_ENOUGH_DISTANCE = 4;
   /** The child gives the worker some space, and only follows once they've moved further away than this. */
   private static final double WATCH_DISTANCE = 3;
   /** How far the worker can move from where the child is heading before the child changes course. */
   private static final double MAX_DESTINATION_DRIFT = 8;
   private static final int GIVE_UP_TICKS = 30 * 20;

   private static final int LEARNING_INTERVAL_TICKS = 20;

   private final float speedModifier;

   private VillagerSkill skill;
   private CivilizedVillager worker;
   @Nullable
   private MediumDistanceTravelTask travelHelper;
   private BlockPos destination;
   private long nextLearningTime;

   public ObserveWork(float speedModifier) {
      super(BehaviourStates.OBSERVING_WORK, MIN_DURATION_TICKS, MAX_DURATION_TICKS, 0);
      this.speedModifier = speedModifier;
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!villager.getInfo().isChild() || !isLearningTime(level))
         return false;

      if (getBehaviourCooldowns().hasCooldown(Cooldowns.START, level.getGameTime()))
         return false;

      if (villager.getBrain().hasMemoryValue(AIRegistry.MM_CONVERSATION.get())
            || villager.getBrain().hasMemoryValue(AIRegistry.MM_LINGERING_AT_BUILDING.get()))
         return false;

      Map<VillagerSkill, List<CivilizedVillager>> workersBySkill = findWorkersBySkill(villager);
      if (workersBySkill.isEmpty())
         return false;

      skill = chooseSkill(villager, new ArrayList<>(workersBySkill.keySet()));
      List<CivilizedVillager> workers = workersBySkill.get(skill);
      worker = workers.get(villager.getRandom().nextInt(workers.size()));
      return true;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      travelHelper = null;
      nextLearningTime = gameTime + LEARNING_INTERVAL_TICKS;
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
   }

   @Override
   protected boolean canStillUse(ServerLevel level, CivilizedVillager villager, long gameTime) {
      return villager.getInfo().isChild() && isLearningTime(level) && isAtWork(worker) && !worker.isRemoved();
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {
      double distance = villager.distanceTo(worker);

      // once the child starts walking over, they keep going until they've properly caught up
      if (travelHelper != null || distance > WATCH_DISTANCE)
         followWorker(level, villager, gameTime);

      if (distance > WATCH_DISTANCE)
         return;

      Optional<PositionTracker> memory = worker.getBrain().getMemory(MemoryModuleType.LOOK_TARGET);
      PositionTracker positionTracker = memory.orElseGet(() -> new EntityTracker(worker, true));

      villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, positionTracker);

      if (gameTime < nextLearningTime)
         return;

      nextLearningTime = gameTime + LEARNING_INTERVAL_TICKS;
      villager.getSkillTraining().gainWorkObservationXp(skill, LEARNING_INTERVAL_TICKS);
   }

   private void followWorker(ServerLevel level, CivilizedVillager villager, long gameTime) {
      if (travelHelper == null || !worker.blockPosition().closerThan(destination, MAX_DESTINATION_DRIFT))
         startWalkingToWorker(villager);

      if (travelHelper.isJourneySuccessful()) {
         travelHelper = null;
         return;
      }

      if (travelHelper.isJourneyFailed()) {
         getBehaviourCooldowns().startCooldown(Cooldowns.START, COOLDOWN_AFTER_FAILED_JOURNEY, gameTime);
         doStop(level, villager, gameTime);
         return;
      }

      travelHelper.walkToPoi(gameTime);
   }

   private void startWalkingToWorker(CivilizedVillager villager) {
      destination = worker.blockPosition();
      travelHelper =
            new MediumDistanceTravelTask(
                  villager,
                  destination,
                  (v, target, closeEnough) -> target.pos().distManhattan(v.blockPosition()) <= closeEnough,
                  speedModifier,
                  CLOSE_ENOUGH_DISTANCE,
                  300,
                  GIVE_UP_TICKS);
   }

   private Map<VillagerSkill, List<CivilizedVillager>> findWorkersBySkill(CivilizedVillager child) {
      Map<VillagerSkill, List<CivilizedVillager>> workersBySkill = new EnumMap<>(VillagerSkill.class);

      UUID settlementId = child.getInfo().getSettlementId();
      if (settlementId == null)
         return workersBySkill;

      for (CivilizedVillager citizen : LoadedVillagers
            .matching(ServerVillagerStore.INSTANCE.getCitizens(settlementId))) {
         if (!isAtWork(citizen) || citizen.level() != child.level())
            continue;

         VillagerSkill taught = citizen.getInfo().getOccupation().relevantSkill();
         if (taught == null || !child.getInfo().getSkills().isCapableOf(taught))
            continue;

         workersBySkill.computeIfAbsent(taught, s -> new ArrayList<>()).add(citizen);
      }
      return workersBySkill;
   }

   private VillagerSkill chooseSkill(CivilizedVillager child, List<VillagerSkill> available) {
      RandomSource random = child.getRandom();
      if (random.nextFloat() < CONTINUE_LEARNING_CHANCE) {
         Optional<VillagerSkill> startedSkill = chooseAlreadyStartedSkill(child, available);
         if (startedSkill.isPresent())
            return startedSkill.get();
      }

      return available.get(random.nextInt(available.size()));
   }

   /**
    * Prefers skills the child is best at. This is so that the child grows up being reasonably good at a particular
    * skill and not mediocre at everything.
    */
   private Optional<VillagerSkill> chooseAlreadyStartedSkill(CivilizedVillager child, List<VillagerSkill> available) {
      VillagerSkills skills = child.getInfo().getSkills();
      int combinedXp = 0;
      for (VillagerSkill candidate : available)
         combinedXp += skills.getTotalXp(candidate).orElse(0);

      if (combinedXp <= 0)
         return Optional.empty();

      int roll = child.getRandom().nextInt(combinedXp);
      for (VillagerSkill candidate : available) {
         roll -= skills.getTotalXp(candidate).orElse(0);
         if (roll < 0)
            return Optional.of(candidate);
      }
      return Optional.empty();
   }

   private static boolean isLearningTime(ServerLevel level) {
      return WorkShift.MORNING.isWorkTime(level.getOverworldClockTime() % 24000);
   }

   private static boolean isAtWork(CivilizedVillager villager) {
      return villager.isAlive() && villager.getBrain().isActive(Activity.WORK);
   }

   @Override
   public Component description() {
      return Component.translatable(
            "villager.behaviour.observing_work.description",
            Component.translatable("villager.skill." + skill.name().toLowerCase()));
   }
}
