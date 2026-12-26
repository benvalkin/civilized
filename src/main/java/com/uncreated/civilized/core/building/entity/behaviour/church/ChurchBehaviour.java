package com.uncreated.civilized.core.building.entity.behaviour.church;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.entity.behaviour.FamilyHomeBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.counselling.CounsellingOrchestrator;
import com.uncreated.civilized.core.building.entity.behaviour.church.sermon.SermonOrchestrator;
import com.uncreated.civilized.core.building.entity.behaviour.church.wedding.WeddingOrchestrator;
import com.uncreated.civilized.core.building.state.ChurchState;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.entity.CitizenBehaviour;
import com.uncreated.civilized.entity.CivilizedVillager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.schedule.Activity;

public class ChurchBehaviour extends FamilyHomeBehaviour {

   private static final int EVENT_UPDATE_INTERVAL_TICKS = 20;

   private @Nullable ChurchSeating seating;

   private final List<ChurchEventOrchestrator> eventOrchestrators;

   public ChurchBehaviour(LoadedBuilding entity) {
      super(entity);
      // event orchestrators call try start in the order that they appear in this list, therefore if two events can
      // start at the same time, the most important one should come first.
      this.eventOrchestrators =
            List.of(new SermonOrchestrator(this), new WeddingOrchestrator(this), new CounsellingOrchestrator(this));
   }

   public @Nullable ActiveChurchEvent getActiveEvent() {
      return state().getActiveEvent();
   }

   public void setActiveEvent(ActiveChurchEvent event) {
      state().setActiveEvent(event);
   }

   /** Where the villager should stand during the active event. */
   public Optional<BlockPos> findSpotFor(CivilizedVillager villager) {
      ActiveChurchEvent event = getActiveEvent();
      if (event == null || seating == null)
         return Optional.empty();

      if (event.isPriest(villager.getVillagerId()))
         return Optional.of(seating.priestSpot());

      int seat = event.getAttendeeIds().indexOf(villager.getVillagerId());
      if (seat < 0 || seat >= seating.seats().size())
         return Optional.empty();

      return Optional.of(seating.seats().get(seat));
   }

   /**
    * @return a list of all currently loaded villagers who are currently attending this event. Does not include invited
    *         villagers who did not make it to the church.
    */
   public List<CivilizedVillager> findPresentAttendees() {
      ActiveChurchEvent event = getActiveEvent();
      if (event == null)
         return List.of();

      return LoadedVillagers.matching(event.getAttendeeIds()).stream().filter(this::isPresentAtChurchEvent).toList();
   }

   private boolean isPresentAtChurchEvent(CivilizedVillager villager) {
      return villager.isAttendingChurchEvent() && getBuilding().getBounds().contains(villager.blockPosition());
   }

   @Override
   public void serverTick(ServerLevel level, long gameTime, long dayTime) {
      super.serverTick(level, gameTime, dayTime);

      if (gameTime % EVENT_UPDATE_INTERVAL_TICKS != 0)
         return;

      if (getActiveEvent() == null)
         tryStartEvent(level, gameTime, dayTime);
      else
         tickEvent(getActiveEvent(), level, gameTime, dayTime);
   }

   private void tryStartEvent(ServerLevel level, long gameTime, long dayTime) {
      for (ChurchEventOrchestrator orchestrator : eventOrchestrators) {
         Optional<NewChurchEvent> newEvent = orchestrator.tryStart(level, gameTime, dayTime);
         if (newEvent.isEmpty())
            continue;

         seating = newEvent.get().seating();
         setActiveEvent(newEvent.get().event());
         ServerBuildingsStore.INSTANCE.setDirty();
         return;
      }
   }

   public Optional<CivilizedVillager> findAvailablePriest() {
      List<VillagerInfo> workers = BuildingUtil.getAssignedWorkers(getBuilding(), ServerVillagerStore.INSTANCE);
      for (CivilizedVillager worker : LoadedVillagers.matching(workers)) {

         if (!worker.getInfo().getOccupation().is(VillagerOccupations.PRIEST))
            continue;

         // i.e. not asleep, on strike, routed, etc.
         if (worker.getBrain().isActive(Activity.IDLE) || worker.getBrain().isActive(Activity.WORK))
            return Optional.of(worker);
      }
      return Optional.empty();
   }

   /** Whether the villager can leave what they're doing in order to attend an event. */
   public boolean canBeCalledAway(CivilizedVillager citizen) {
      return citizen.getBrain().isActive(Activity.IDLE) || citizen.getBrain().isActive(Activity.WORK)
            || citizen.isOnStrike();
   }

   private void tickEvent(ActiveChurchEvent event, ServerLevel level, long gameTime, long dayTime) {

      Optional<CivilizedVillager> priest = LoadedVillagers.find(event.getPriestId());

      // check if priest can still do the event
      boolean priestNoLongerExists = ServerVillagerStore.INSTANCE.find(event.getPriestId()).isEmpty();
      boolean priestIsFleeing = priest.isPresent() && priest.get().isRouted();
      if (priestNoLongerExists || priestIsFleeing) {
         endEvent();
         return;
      }

      callParticipants(event);

      // setup seating if not setup yet
      if (seating == null) {
         seating = event.findSeating(getBuilding(), level).orElse(null);
         if (seating == null) {
            endEvent();
            return;
         }
      }

      boolean priestIsPresent = priest.isPresent() && isPresentAtChurchEvent(priest.get());

      // check if event is finished
      if (event.isFinished(gameTime)) {
         if (priestIsPresent)
            event.onEventEnded(this, priest.get(), dayTime);
         endEvent();
         return;
      }

      if (event.hasBegun())
         return;

      // event has not begun yet; we need to start it once everyone has arrived (or it's overdue)
      List<CivilizedVillager> presentAttendees = findPresentAttendees();
      boolean everyoneIsPresent = presentAttendees.size() == event.getAttendeeIds().size();
      boolean isOverdue = event.isGatheringOverdue(gameTime);
      if (priestIsPresent && (everyoneIsPresent || isOverdue && event.canBeginWith(presentAttendees))) {
         event.begin(gameTime);
         ServerBuildingsStore.INSTANCE.setDirty();
      } else if (isOverdue) {
         endEvent();
      }
   }

   private void callParticipants(ActiveChurchEvent event) {
      LoadedVillagers.find(event.getPriestId()).ifPresent(this::callToChurch);
      for (CivilizedVillager attendee : LoadedVillagers.matching(event.getAttendeeIds()))
         callToChurch(attendee);
   }

   private void callToChurch(CivilizedVillager villager) {
      CitizenBehaviour.tryGet(villager)
            .ifPresent(citizen -> citizen.setAttendingChurchId(getBuilding().getBuildingId()));
   }

   private void endEvent() {
      seating = null;
      state().setActiveEvent(null);
      ServerBuildingsStore.INSTANCE.setDirty();
   }

   public ChurchState state() {
      return (ChurchState) getBuilding().getState();
   }
}
