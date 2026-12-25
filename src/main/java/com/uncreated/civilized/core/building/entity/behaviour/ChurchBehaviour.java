package com.uncreated.civilized.core.building.entity.behaviour;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.church.ChurchEventType;
import com.uncreated.civilized.core.building.church.ChurchSeating;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.state.ChurchState;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.settlement.festival.Festival;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.skills.VillagerSkill;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.CitizenBehaviour;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.VillagerXpValues;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.schedule.Activity;

public class ChurchBehaviour extends FamilyHomeBehaviour {

   private static final int EVENT_UPDATE_INTERVAL_TICKS = 20;

   // morning service should be before most citizens work starts (morning shift starts at 7am)
   private static final int SERMON_TIME = WorkShift.CLOCK_6AM + 2 * 20;

   private static final int LATEST_POSSIBLE_SERMON_TIME = WorkShift.CLOCK_7AM;

   private @Nullable ChurchSeating seating;

   public ChurchBehaviour(LoadedBuilding entity) {
      super(entity);
   }

   public static int maxCongregation(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return 24;
      if (upgradeLevel == 2)
         return 16;
      return 10;
   }

   public @Nullable ActiveChurchEvent getActiveEvent() {
      return state().getActiveEvent();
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

   /** @return who list of all currently loaded villagers who are currently attending this event. */
   public List<CivilizedVillager> findPresentAttendees() {
      ActiveChurchEvent event = getActiveEvent();
      if (event == null)
         return List.of();

      return LoadedVillagers.matching(event.getAttendeeIds())
            .stream()
            .filter(this::isPresentAtChurchEvent)
            .toList();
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
         tryStartSermon(level, gameTime, dayTime);
      else
         tickEvent(getActiveEvent(), level, gameTime, dayTime);
   }

   private void tryStartSermon(ServerLevel level, long gameTime, long dayTime) {
      long day = dayTime / 24000;
      long todayTime = dayTime % 24000;
      if (todayTime < SERMON_TIME || todayTime >= LATEST_POSSIBLE_SERMON_TIME || state().getLastSermonDay() == day)
         return;

      if (isFestivalUnderway())
         return;

      Optional<CivilizedVillager> priest = findAvailablePriest();
      if (priest.isEmpty())
         return;

      List<CivilizedVillager> candidates = findSermonCandidates(level, priest.get());
      if (candidates.isEmpty())
         return;

      Optional<ChurchSeating> seating_ = ChurchSeating.find(getBuilding().getBounds(), level);
      if (seating_.isEmpty())
         return;

      seating = seating_.get();

      int capacity = Math.min(maxCongregation(getBuilding().getUpgradeLevel()), seating.seats().size());
      List<UUID> invited = candidates.stream().limit(capacity).map(CivilizedVillager::getVillagerId).toList();

      ActiveChurchEvent churchEvent =
            new ActiveChurchEvent(ChurchEventType.SERMON, priest.get().getVillagerId(), invited, gameTime);
      state().setLastSermonDay(day);
      state().setActiveEvent(churchEvent);
      ServerBuildingsStore.INSTANCE.setDirty();
   }

   private boolean isFestivalUnderway() {
      return ServerSettlementsStore.INSTANCE.find(getBuilding().getSettlementId())
            .filter(settlement -> Festival.isUnderway(settlement.getState()))
            .isPresent();
   }

   private Optional<CivilizedVillager> findAvailablePriest() {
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

   /** Idle citizens who haven't been to a sermon recently, in the order they should be invited. */
   private List<CivilizedVillager> findSermonCandidates(ServerLevel level, CivilizedVillager priest) {
      List<CivilizedVillager> candidates = new ArrayList<>();
      for (CivilizedVillager citizen : LoadedVillagers
            .matching(ServerVillagerStore.INSTANCE.getCitizens(getBuilding().getSettlementId()))) {

         if (citizen.level() != level)
            continue;

         if (citizen == priest)
            continue;

         if (!citizen.getBrain().isActive(Activity.IDLE))
            continue;

         if (citizen.getMood().hasMemory(MoodModifiers.Memory.ATTENDED_SERMON))
            continue;

         if (citizen.getInfo().getOccupation().is(VillagerOccupations.PRIEST))
            continue; // other priests don't get invited to attend this sermon

         candidates.add(citizen);
      }

      Util.shuffle(candidates, level.getRandom());
      // children only fill the seats that are left over
      candidates.sort(Comparator.comparing(citizen -> citizen.getInfo().isChild()));
      return candidates;
   }

   private void tickEvent(ActiveChurchEvent event, ServerLevel level, long gameTime, long dayTime) {

      Optional<CivilizedVillager> priest = LoadedVillagers.find(event.getPriestId());

      // check if priest can still do the event
      boolean priestNoLongerExists = ServerVillagerStore.INSTANCE.find(event.getPriestId()).isEmpty();
      boolean priestCannotContinueSermon = priest.isPresent() && (priest.get().isOnStrike() || priest.get().isRouted());
      if (priestNoLongerExists || priestCannotContinueSermon) {
         endEvent();
         return;
      }

      callParticipants(event);

      // setup seating if not setup yet
      if (seating == null) {
         seating = ChurchSeating.find(getBuilding().getBounds(), level).orElse(null);
         if (seating == null) {
            endEvent();
            return;
         }
      }

      boolean priestIsPresent = priest.isPresent() && isPresentAtChurchEvent(priest.get());

      // check if event is finished
      if (event.isFinished(gameTime)) {
         if (priestIsPresent)
            awardSermonBenefits(priest.get(), dayTime);
         endEvent();
         return;
      }

      if (event.hasBegun())
         return;

      // event has not begun yet; we need to start it once everyone has arrived (or it's overdue)
      boolean everyoneIsPresent = priestIsPresent && findPresentAttendees().size() == event.getAttendeeIds().size();
      boolean isOverdue = event.isGatheringOverdue(gameTime);
      if (everyoneIsPresent || isOverdue && priestIsPresent) {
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

   private void awardSermonBenefits(CivilizedVillager priest, long dayTime) {
      int socialLevel = priest.getInfo().getSkills().getLevel(VillagerSkill.SOCIAL);
      for (CivilizedVillager attendee : findPresentAttendees())
         attendee.getMood().addMemory(MoodModifiers.Memory.ATTENDED_SERMON.create(socialLevel, dayTime));

      priest.getSkillTraining().gainWorkXp(VillagerXpValues.XP_GIVE_SERMON, getBuilding());
   }

   private void endEvent() {
      seating = null;
      state().setActiveEvent(null);
      ServerBuildingsStore.INSTANCE.setDirty();
   }

   private ChurchState state() {
      return (ChurchState) getBuilding().getState();
   }
}
