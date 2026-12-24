package com.uncreated.civilized.entity.behaviour.social;

import static com.uncreated.civilized.entity.behaviour.social.Socialize.conversationFromMemory;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.Settlement;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;
import com.uncreated.civilized.entity.behaviour.Cooldowns;
import com.uncreated.civilized.entity.behaviour.StatefulBehaviour;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * A game of tag between children. The child that starts the game is the chaser, and everyone they invited runs away
 * from them. The game ends as soon as the chaser catches somebody. The players are kept track of with a
 * {@link Conversation}, which also stops others from trying to chat with them during the game.
 */
public class PlayTag extends StatefulBehaviour {

   private static final int MAX_GAME_TICKS = 60 * 20;
   private static final Duration COOLDOWN = Duration.ofSeconds(60);
   private static final double INVITE_RANGE = 20;
   private static final int MAX_PLAYERS = 5;

   /** Gives the runners a chance to get away first, since they're often standing right next to the chaser. */
   private static final int HEAD_START_TICKS = 3 * 20;
   private static final double TAG_DISTANCE = 1.5;

   private static final float RUNNER_SPEED_FRACTION = 0.9F;
   /** Runners let the chaser come this close before they run away, and then don't stop until they're at a safe distance. */
   private static final double START_FLEEING_DISTANCE = 7;
   private static final double SAFE_DISTANCE = 10;
   /** Runners further away than this walk back towards the chaser. */
   private static final double MAX_DISTANCE_FROM_CHASER = SAFE_DISTANCE + 1;

   private static final int FLEE_RADIUS = 10;
   private static final int FLEE_Y_RANGE = 4;
   private static final int FLEE_SPOT_ATTEMPTS = 5;
   private static final int CHANGE_DIRECTION_INTERVAL_TICKS = 2 * 20;

   private final float walkSpeed;
   private final float chaseSpeed;

   private long chaseStartTime;
   private long nextDirectionChangeTime;
   private boolean fleeing;

   public PlayTag(float walkSpeed, float chaseSpeed) {
      super(BehaviourStates.PLAYING_TAG, MAX_GAME_TICKS, 0);
      this.walkSpeed = walkSpeed;
      this.chaseSpeed = chaseSpeed;
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (!villager.getInfo().isChild())
         return false;

      // invited by another child
      if (conversationFromMemory(villager).isPresent())
         return true;

      if (getBehaviourCooldowns().hasCooldown(Cooldowns.START, level.getGameTime()))
         return false;

      return tryStartGame(level, villager);
   }

   private boolean tryStartGame(ServerLevel level, CivilizedVillager chaser) {
      Conversation game = new Conversation(chaser, ConversationTopic.PLAYING_TAG, MAX_PLAYERS);
      boolean anyoneJoined = false;
      for (CivilizedVillager child : findChildrenToInvite(level, chaser))
         anyoneJoined |= child.tryJoinConversation(game);

      if (anyoneJoined)
         chaser.getBrain().setMemory(AIRegistry.MM_CONVERSATION.get(), game);
      return anyoneJoined;
   }

   private static List<CivilizedVillager> findChildrenToInvite(ServerLevel level, CivilizedVillager chaser) {
      UUID settlementId = chaser.getInfo().getSettlementId();
      if (settlementId == null)
         return List.of();

      List<CivilizedVillager> children =
            level.getEntitiesOfClass(
                  CivilizedVillager.class,
                  chaser.getBoundingBox().inflate(INVITE_RANGE),
                  other -> other != chaser && other.getInfo().isChild()
                        && settlementId.equals(other.getInfo().getSettlementId()) && !isBusy(other));
      children.sort(Comparator.comparingDouble(chaser::distanceToSqr));
      return children;
   }

   private static boolean isBusy(CivilizedVillager child) {
      return child.getCurrentBehaviourControl()
            .map(control -> control.getStateMachine().currentState() == BehaviourStates.OBSERVING_WORK)
            .orElse(false);
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      chaseStartTime = gameTime + HEAD_START_TICKS;
      nextDirectionChangeTime = gameTime;
      fleeing = false;
   }

   @Override
   protected void tick(ServerLevel level, CivilizedVillager villager, long gameTime) {
      Conversation game = conversationFromMemory(villager).orElse(null);
      if (game == null) {
         doStop(level, villager, gameTime);
         return;
      }

      if (game.getHost() == villager)
         tickChaser(level, villager, game, gameTime);
      else
         tickRunner(level, villager, game, gameTime);
   }

   private void tickChaser(ServerLevel level, CivilizedVillager chaser, Conversation game, long gameTime) {
      CivilizedVillager runner = findNearestRunner(chaser, game);
      if (runner == null) {
         doStop(level, chaser, gameTime);
         return;
      }

      chaser.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(runner, true));
      if (gameTime < chaseStartTime)
         return;

      if (chaser.distanceTo(runner) <= TAG_DISTANCE) {
         chaser.swing(InteractionHand.MAIN_HAND);
         doStop(level, chaser, gameTime);
         return;
      }

      chaser.getBrain()
            .setMemory(
                  MemoryModuleType.WALK_TARGET,
                  new WalkTarget(new EntityTracker(runner, false), chaseSpeed, 0));
   }

   @Nullable
   private static CivilizedVillager findNearestRunner(CivilizedVillager chaser, Conversation game) {
      CivilizedVillager nearest = null;
      for (CivilizedVillager runner : game.othersThan(chaser)) {
         if (!isPlaying(runner, game))
            continue;
         if (nearest == null || chaser.distanceToSqr(runner) < chaser.distanceToSqr(nearest))
            nearest = runner;
      }
      return nearest;
   }

   private static boolean isPlaying(CivilizedVillager villager, Conversation game) {
      return villager.isAlive() && conversationFromMemory(villager).filter(g -> g == game).isPresent();
   }

   private void tickRunner(ServerLevel level, CivilizedVillager runner, Conversation game, long gameTime) {
      CivilizedVillager chaser = game.getHost();
      if (!isPlaying(chaser, game)) {
         doStop(level, runner, gameTime);
         return;
      }

      double distance = runner.distanceTo(chaser);
      if (distance < (fleeing ? SAFE_DISTANCE : START_FLEEING_DISTANCE)) {
         fleeFrom(chaser, level, runner, gameTime);
         return;
      }

      if (fleeing) {
         fleeing = false;
         runner.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      }

      runner.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(chaser, true));
      if (distance > MAX_DISTANCE_FROM_CHASER)
         runner.getBrain()
               .setMemory(
                     MemoryModuleType.WALK_TARGET,
                     new WalkTarget(new EntityTracker(chaser, false), walkSpeed, (int) SAFE_DISTANCE));
   }

   private void fleeFrom(CivilizedVillager chaser, ServerLevel level, CivilizedVillager runner, long gameTime) {
      boolean stillRunning = fleeing && runner.getBrain().hasMemoryValue(MemoryModuleType.WALK_TARGET);
      if (stillRunning && gameTime < nextDirectionChangeTime)
         return;

      fleeing = true;
      nextDirectionChangeTime = gameTime + CHANGE_DIRECTION_INTERVAL_TICKS;
      runner.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);

      Vec3 fleeSpot = findFleeSpot(chaser, level, runner);
      if (fleeSpot != null)
         runner.getBrain()
               .setMemory(
                     MemoryModuleType.WALK_TARGET,
                     new WalkTarget(fleeSpot, chaseSpeed * RUNNER_SPEED_FRACTION, 1));
   }

   @Nullable
   private static Vec3 findFleeSpot(CivilizedVillager chaser, ServerLevel level, CivilizedVillager runner) {
      Vec3 furthestSpot = null;
      for (int i = 0; i < FLEE_SPOT_ATTEMPTS; i++) {
         Vec3 spot = LandRandomPos.getPosAway(runner, FLEE_RADIUS, FLEE_Y_RANGE, chaser.position());
         if (spot == null || !isGoodPlaceToPlay(BlockPos.containing(spot), level, runner))
            continue;
         if (furthestSpot == null || chaser.distanceToSqr(spot) > chaser.distanceToSqr(furthestSpot))
            furthestSpot = spot;
      }
      if (furthestSpot != null)
         return furthestSpot;

      // cornered or at the edge of the settlement, so try to slip past the chaser instead
      for (int i = 0; i < FLEE_SPOT_ATTEMPTS; i++) {
         Vec3 spot = LandRandomPos.getPos(runner, FLEE_RADIUS, FLEE_Y_RANGE);
         if (spot != null && isGoodPlaceToPlay(BlockPos.containing(spot), level, runner))
            return spot;
      }
      return null;
   }

   private static boolean isGoodPlaceToPlay(BlockPos pos, ServerLevel level, CivilizedVillager villager) {
      // avoid playing outside the settlement
      Optional<Settlement> settlement = ServerSettlementsStore.INSTANCE.find(villager.getInfo().getSettlementId());
      if (settlement.isPresent() && !settlement.get().getBounds().contains(pos))
         return false;

      // or inside a building
      Optional<Building> building = ServerBuildingsStore.INSTANCE.findEnclosingBuilding(pos, level);
      return building.isEmpty() || building.get().getBuildingType() == BuildingTypes.TOWN_SQUARE;
   }

   @Override
   protected void stop(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.stop(level, villager, gameTime);

      // the game ends for everyone once the chaser leaves, which the runners notice on their next tick
      villager.getBrain().getMemory(AIRegistry.MM_CONVERSATION.get()).ifPresent(game -> game.leave(villager));
      villager.getBrain().eraseMemory(AIRegistry.MM_CONVERSATION.get());
      villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
      villager.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);

      getBehaviourCooldowns().startCooldown(Cooldowns.START, COOLDOWN, gameTime);
   }
}
