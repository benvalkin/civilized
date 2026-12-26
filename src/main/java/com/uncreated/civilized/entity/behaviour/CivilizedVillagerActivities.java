package com.uncreated.civilized.entity.behaviour;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.uncreated.civilized.core.settlement.festival.Festival;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.church.AttendSermon;
import com.uncreated.civilized.entity.behaviour.church.AttendWedding;
import com.uncreated.civilized.entity.behaviour.church.Counsel;
import com.uncreated.civilized.entity.behaviour.church.GiveSermon;
import com.uncreated.civilized.entity.behaviour.social.EntertainGuests;
import com.uncreated.civilized.entity.behaviour.social.Flirt;
import com.uncreated.civilized.entity.behaviour.social.HostGuests;
import com.uncreated.civilized.entity.behaviour.social.PlayTag;
import com.uncreated.civilized.entity.behaviour.social.Socialize;
import com.uncreated.civilized.entity.behaviour.social.VisitChurch;
import com.uncreated.civilized.entity.behaviour.social.VisitEntertainmentPlace;
import com.uncreated.civilized.entity.behaviour.strike.GoToTownSquare;
import com.uncreated.civilized.entity.behaviour.strike.StrikeBehaviourControl;
import com.uncreated.civilized.entity.behaviour.worker.WorkStates;
import com.uncreated.civilized.entity.behaviour.worker.common.logistics.CheckOffloadInventories;
import com.uncreated.civilized.entity.behaviour.worker.common.logistics.DropOffItemsAtBuilding;
import com.uncreated.civilized.entity.behaviour.worker.common.logistics.TakeItemsToInventory;
import com.uncreated.civilized.neoforge.registration.ai.AIRegistry;
import com.uncreated.civilized.neoforge.registration.entity.EntityRegistry;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.DoNothing;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTarget;
import net.minecraft.world.entity.ai.behavior.ShufflingList;
import net.minecraft.world.entity.ai.behavior.Swim;
import net.minecraft.world.entity.ai.behavior.WakeUp;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;

public class CivilizedVillagerActivities {

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getRestPackage(
         float speedModifier) {
      return ImmutableList.of(
            Pair.of(2, new SleepInBed(speedModifier)),
            // Pair.of(3, ValidateNearbyPoi.create((p_217495_) -> p_217495_.is(PoiTypes.HOME), MemoryModuleType.HOME)),
            Pair.of(
                  5,
                  new RunOne( // for now, do nothing at home
                        ImmutableMap.of(MemoryModuleType.HOME, MemoryStatus.VALUE_PRESENT),
                        ImmutableList.of(
                              // Pair.of(SetClosestHomeAsWalkTarget.create(speedModifier), 1),
                              // Pair.of(InsideBrownianWalk.create(speedModifier), 4),
                              // Pair.of(GoToClosestVillage.create(speedModifier, 4), 2),
                              Pair.of(new DoNothing(20, 40), 2)))),
            getMinimalLookBehavior());
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getCorePackage(
         float speedModifier) {
      return ImmutableList.of(
            Pair.of(0, new MoveToTargetSink()),
            Pair.of(0, new Swim(0.8F)),
            Pair.of(0, InteractWithDoorAndGate.create()),
            Pair.of(0, new LookAtTargetSink(45, 90)),
            Pair.of(0, new InvalidateImportantLocations()),
            // wakes up villagers that are still asleep outside of rest time, e.g. after being loaded in asleep
            Pair.of(0, WakeUp.create()));
   }

   public static IdleBehaviourControl createIdleBehaviourControl(float speedModifier) {
      return new IdleBehaviourControl(
            ImmutableList.of(
                  new CheckOffloadInventories(),
                  new EatFood(BehaviourStates.EATING_FOOD),
                  new TakeItemsToInventory(),
                  new DropOffItemsAtBuilding(),
                  new IdleStrollAroundSettlement(5, 3, speedModifier),
                  new Socialize(speedModifier),
                  new Flirt(speedModifier, Flirt.BASE_RELATIONSHIP_SUCCESS_ODDS, false),
                  new HostGuests(speedModifier),
                  new EntertainGuests(speedModifier),
                  new VisitChurch(0.4F),
                  new VisitEntertainmentPlace(0.4F),
                  new ObserveWork(0.45F),
                  new PlayTag(0.35F, 0.5F)),
            ImmutableList.of(
                  WorkStates.OFFLOAD_INVENTORIES_AFTER_WORK,
                  WorkStates.DROPPING_OFF_ITEMS_AT_BUILDING,
                  BehaviourStates.EATING_FOOD),
            new ShufflingList<BehaviourState>().add(BehaviourStates.SOCIALISING, 10)
                  .add(BehaviourStates.FLIRTING, 1)
                  .add(BehaviourStates.HOSTING_GUESTS, 4)
                  .add(BehaviourStates.ENTERTAINING_GUESTS, 4)
                  .add(BehaviourStates.IDLE_STROLL_AROUND_SETTLEMENT, 5)
                  .add(BehaviourStates.VISITING_CHURCH, 1)
                  .add(BehaviourStates.VISITING_ENTERTAINMENT, 1)
                  .add(BehaviourStates.OBSERVING_WORK, 30)
                  .add(BehaviourStates.PLAYING_TAG, 10));
   }

   public static IdleBehaviourControl createStandardVisitorBehaviourControl(float speedModifier) {
      return new IdleBehaviourControl(
            ImmutableList.of(
                  new EatFood(BehaviourStates.EATING_FOOD),
                  new TakeItemsToInventory(),
                  new DropOffItemsAtBuilding(),
                  new CheckOffloadInventories(),
                  new IdleStrollAroundSettlement(5, 3, speedModifier),
                  new Flirt(speedModifier, Flirt.BASE_RELATIONSHIP_SUCCESS_ODDS, false),
                  new Socialize(speedModifier),
                  new VisitChurch(0.4F),
                  new VisitEntertainmentPlace(0.4F)),
            ImmutableList.of(
                  WorkStates.OFFLOAD_INVENTORIES_AFTER_WORK,
                  WorkStates.DROPPING_OFF_ITEMS_AT_BUILDING,
                  BehaviourStates.EATING_FOOD),
            new ShufflingList<BehaviourState>().add(BehaviourStates.SOCIALISING, 8)
                  .add(BehaviourStates.FLIRTING, 1)
                  .add(BehaviourStates.IDLE_STROLL_AROUND_SETTLEMENT, 3)
                  .add(BehaviourStates.VISITING_CHURCH, 1)
                  .add(BehaviourStates.VISITING_ENTERTAINMENT, 1));
   }

   public static IdleBehaviourControl createFestivalBehaviourControl(float speedModifier) {
      return new IdleBehaviourControl(
            AIRegistry.A_ATTENDING_FESTIVAL.get(),
            ImmutableList.of(
                  new EatFood(BehaviourStates.EATING_FOOD),
                  // EatFood queues this when the villager has to fetch food first
                  new TakeItemsToInventory(),
                  new GoToTownSquare(0.5F),
                  new Socialize(speedModifier),
                  new Flirt(speedModifier, Festival.FESTIVAL_RELATIONSHIP_SUCCESS_ODDS, true),
                  new AttendFestival(speedModifier),
                  new IdleStrollAroundSettlement(5, 3, speedModifier)),
            ImmutableList.of(BehaviourStates.EATING_FOOD, BehaviourStates.GOING_TO_TOWN_SQUARE),
            new ShufflingList<BehaviourState>().add(BehaviourStates.SOCIALISING, 10)
                  .add(BehaviourStates.FLIRTING, 2)
                  .add(BehaviourStates.CELEBRATING, 6)
                  // the fallback for when the town square isn't loaded, since there must always be an idle task
                  .add(BehaviourStates.IDLE_STROLL_AROUND_SETTLEMENT, 1));
   }

   public static IdleBehaviourControl createFestivalVisitorBehaviourControl(float speedModifier) {
      return new IdleBehaviourControl(
            AIRegistry.A_ATTENDING_FESTIVAL.get(),
            ImmutableList.of(
                  new EatFood(BehaviourStates.EATING_FOOD),
                  new TakeItemsToInventory(),
                  new GoToTownSquare(0.5F),
                  new Flirt(speedModifier, Festival.FESTIVAL_RELATIONSHIP_SUCCESS_ODDS, true),
                  new Socialize(speedModifier),
                  new AttendFestival(speedModifier),
                  new IdleStrollAroundSettlement(5, 3, speedModifier)),
            ImmutableList.of(BehaviourStates.EATING_FOOD, BehaviourStates.GOING_TO_TOWN_SQUARE),
            new ShufflingList<BehaviourState>().add(BehaviourStates.FLIRTING, 32)
                  .add(BehaviourStates.SOCIALISING, 6)
                  .add(BehaviourStates.CELEBRATING, 4)
                  .add(BehaviourStates.IDLE_STROLL_AROUND_SETTLEMENT, 1));
   }

   public static IdleBehaviourControl createChurchBehaviourControl(float speedModifier) {
      return new IdleBehaviourControl(
            AIRegistry.A_ATTENDING_CHURCH.get(),
            ImmutableList.of(
                  new GiveSermon(0.4F),
                  new AttendSermon(0.5F),
                  new AttendWedding(0.5F),
                  new Counsel(0.5F),
                  new IdleStrollAroundSettlement(5, 3, speedModifier)),
            ImmutableList.of(
                  BehaviourStates.GIVING_SERMON,
                  BehaviourStates.ATTENDING_SERMON,
                  BehaviourStates.ATTENDING_WEDDING,
                  BehaviourStates.COUNSELLING),
            // the fallback for the moment between the event ending and the villager's next activity starting
            new ShufflingList<BehaviourState>().add(BehaviourStates.IDLE_STROLL_AROUND_SETTLEMENT, 1));
   }

   /**
    * A striking villager tries to eat above all else, since hunger is the only mood debuff that the villager can easily
    * remediate on their own. Otherwise, it goes to the town square and mills about there, or strolls around the
    * settlement if there's no town square to go to.
    */
   public static StrikeBehaviourControl createStrikeBehaviourControl(float speedModifier) {
      return new StrikeBehaviourControl(
            ImmutableList.of(
                  new EatFood(BehaviourStates.EATING_FOOD),
                  // EatFood queues this when the villager has to fetch food first
                  new TakeItemsToInventory(),
                  new GoToTownSquare(0.4F),
                  new Strike(speedModifier),
                  new IdleStrollAroundSettlement(5, 3, speedModifier)),
            ImmutableList.of(BehaviourStates.EATING_FOOD),
            ImmutableList.of(
                  BehaviourStates.GOING_TO_TOWN_SQUARE,
                  BehaviourStates.STRIKING,
                  BehaviourStates.IDLE_STROLL_AROUND_SETTLEMENT));
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getStrikePackage(
         StrikeBehaviourControl strikeBehaviourControl) {
      return ImmutableList.of(getFullLookBehavior(), Pair.of(1, strikeBehaviourControl));
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getIdlePackage(
         IdleBehaviourControl idleBehaviourControl) {
      return ImmutableList.of(getFullLookBehavior(), Pair.of(1, idleBehaviourControl));
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getChurchPackage(
         IdleBehaviourControl churchBehaviourControl) {
      // no random look behaviour, so that everyone keeps their eyes on whoever they're meant to
      return ImmutableList.of(Pair.of(1, churchBehaviourControl));
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getPanicPackage(
         float speedModifier) {
      // priority 2, so that Routed ticks after the previous activity's behaviours (priority 1) have stopped. Otherwise
      // their stop methods would erase the walk target Routed sets on its first tick
      return ImmutableList.of(Pair.of(2, new Routed(speedModifier)));
   }

   public static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CivilizedVillager>>> getSpeakToPlayerPackage() {
      return ImmutableList.of(Pair.of(0, new SpeakToPlayer()));
   }

   public static Pair<Integer, BehaviorControl<CivilizedVillager>> getMinimalLookBehavior() {
      return Pair.of(
            5,
            new RunOne(
                  ImmutableList.of(
                        Pair.of(SetEntityLookTarget.create(EntityRegistry.CIVILIZED_VILLAGER.get(), 8.0F), 2),
                        Pair.of(SetEntityLookTarget.create(EntityTypes.PLAYER, 8.0F), 2),
                        Pair.of(new DoNothing(30, 60), 8))));
   }

   public static Pair<Integer, BehaviorControl<CivilizedVillager>> getFullLookBehavior() {
      return Pair.of(
            5,
            new RunOne(
                  ImmutableList.of(
                        Pair.of(SetEntityLookTarget.create(EntityTypes.CAT, 8.0F), 8),
                        Pair.of(SetEntityLookTarget.create(EntityRegistry.CIVILIZED_VILLAGER.get(), 8.0F), 2),
                        Pair.of(SetEntityLookTarget.create(EntityTypes.VILLAGER, 8.0F), 2),
                        Pair.of(SetEntityLookTarget.create(EntityTypes.PLAYER, 8.0F), 2),
                        Pair.of(SetEntityLookTarget.create(MobCategory.CREATURE, 8.0F), 1),
                        Pair.of(SetEntityLookTarget.create(MobCategory.WATER_CREATURE, 8.0F), 1),
                        Pair.of(SetEntityLookTarget.create(MobCategory.AXOLOTLS, 8.0F), 1),
                        Pair.of(SetEntityLookTarget.create(MobCategory.UNDERGROUND_WATER_CREATURE, 8.0F), 1),
                        Pair.of(SetEntityLookTarget.create(MobCategory.WATER_AMBIENT, 8.0F), 1),
                        Pair.of(SetEntityLookTarget.create(MobCategory.MONSTER, 8.0F), 1),
                        Pair.of(new DoNothing(30, 60), 2))));
   }
}
