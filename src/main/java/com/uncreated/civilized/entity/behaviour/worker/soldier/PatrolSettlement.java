package com.uncreated.civilized.entity.behaviour.worker.soldier;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.settlement.defense.patrol.PatrolRoute;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.Cooldowns;
import com.uncreated.civilized.entity.behaviour.MediumDistanceTravelTask;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.WorkTaskBehaviour;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;

/**
 * Walks one lap of the soldier's post's patrol route, pausing to look around at each waypoint. Waypoints that can't be
 * reached in time are skipped. After a lap, the soldier stands by at their post for a while before patrolling again.
 */
public class PatrolSettlement extends WorkTaskBehaviour {

   private static final float PATROL_SPEED = 0.35f;
   private static final int CLOSE_ENOUGH_DISTANCE = 2;
   /** Long enough to walk a lap around a large settlement. */
   private static final int MAX_PATROL_TICKS = 10 * 60 * 20;
   /** A waypoint that hasn't been reached by then is skipped. */
   private static final int WAYPOINT_TIMEOUT_TICKS = 40 * 20;
   private static final int MIN_PAUSE_TICKS = 3 * 20;
   private static final int MAX_PAUSE_TICKS = 6 * 20;
   private static final int LOOK_AROUND_INTERVAL_TICKS = 2 * 20;
   private static final int LOOK_AROUND_DISTANCE = 8;
   private static final Duration MIN_STANDBY = Duration.ofSeconds(60);
   private static final Duration MAX_STANDBY = Duration.ofSeconds(120);

   private PatrolRoute route;
   private int waypointIndex;
   private int waypointsLeft;
   private MediumDistanceTravelTask travelHelper;
   private long waypointStartTime;
   private long pauseUntil;
   private long nextLookAroundTime;

   public PatrolSettlement() {
      super(WorkStates.PATROL_SETTLEMENT, true, MAX_PATROL_TICKS, 0);
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (getBehaviourCooldowns().hasCooldown(Cooldowns.START, level.getGameTime()))
         return false;

      if (!super.checkExtraStartConditions(level, villager))
         return false;

      Optional<PatrolRoute> patrolRoute =
            getSettlement().getBehaviour().getPatrolRoutes().routeFor(getWorksite(), level.getGameTime());
      if (patrolRoute.isEmpty())
         return false;

      route = patrolRoute.get();
      return true;
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      List<VillagerInfo> patrollers = findPatrollers();
      waypointIndex = route.startIndexFor(indexOf(patrollers, villager), patrollers.size());
      waypointsLeft = route.size();
      pauseUntil = 0;
      startWalkingToWaypoint(villager, gameTime);
   }

   private List<VillagerInfo> findPatrollers() {
      List<VillagerInfo> patrollers =
            new ArrayList<>(BuildingUtil.getAssignedWorkers(getWorksite().getBuilding(), ServerVillagerStore.INSTANCE));
      // a stable order, so that each soldier keeps the same place on the route between laps
      patrollers.sort(Comparator.comparing(VillagerInfo::getVillagerId));
      return patrollers;
   }

   private static int indexOf(List<VillagerInfo> patrollers, CivilizedVillager villager) {
      for (int i = 0; i < patrollers.size(); i++) {
         if (patrollers.get(i).getVillagerId().equals(villager.getInfo().getVillagerId()))
            return i;
      }
      return 0;
   }

   private void startWalkingToWaypoint(CivilizedVillager villager, long gameTime) {
      waypointStartTime = gameTime;
      travelHelper =
            new MediumDistanceTravelTask(
                  villager,
                  route.waypoint(waypointIndex),
                  (v, target, closeEnough) -> target.pos().distManhattan(v.blockPosition()) <= closeEnough,
                  PATROL_SPEED,
                  CLOSE_ENOUGH_DISTANCE,
                  300,
                  WAYPOINT_TIMEOUT_TICKS);
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {
      if (gameTime < pauseUntil) {
         lookAround(villager, gameTime);
         return;
      }

      if (pauseUntil != 0) {
         // just finished pausing at a waypoint
         pauseUntil = 0;
         nextWaypoint(level, villager, gameTime);
         return;
      }

      if (travelHelper.isJourneySuccessful()) {
         villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
         pauseUntil = gameTime + villager.getRandom().nextIntBetweenInclusive(MIN_PAUSE_TICKS, MAX_PAUSE_TICKS);
         nextLookAroundTime = gameTime;
         return;
      }

      if (gameTime - waypointStartTime > WAYPOINT_TIMEOUT_TICKS) {
         nextWaypoint(level, villager, gameTime);
         return;
      }

      travelHelper.walkToPoi(gameTime);
   }

   private void nextWaypoint(ServerLevel level, CivilizedVillager villager, long gameTime) {
      waypointsLeft--;
      if (waypointsLeft <= 0) {
         doStop(level, villager, gameTime);
         return;
      }

      waypointIndex++;
      startWalkingToWaypoint(villager, gameTime);
   }

   private void lookAround(CivilizedVillager villager, long gameTime) {
      if (gameTime < nextLookAroundTime)
         return;

      nextLookAroundTime = gameTime + LOOK_AROUND_INTERVAL_TICKS;
      double angle = villager.getRandom().nextDouble() * Math.PI * 2;
      Vec3 lookAt =
            villager.getEyePosition()
                  .add(Math.cos(angle) * LOOK_AROUND_DISTANCE, 0, Math.sin(angle) * LOOK_AROUND_DISTANCE);
      villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(lookAt));
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);
      villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);

      int standbySeconds =
            villager.getRandom()
                  .nextIntBetweenInclusive((int) MIN_STANDBY.toSeconds(), (int) MAX_STANDBY.toSeconds());
      getBehaviourCooldowns().startCooldown(Cooldowns.START, Duration.ofSeconds(standbySeconds), gameTime);
   }
}
