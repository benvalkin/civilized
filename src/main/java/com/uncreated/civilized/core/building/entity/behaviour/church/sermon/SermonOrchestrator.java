package com.uncreated.civilized.core.building.entity.behaviour.church.sermon;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventOrchestrator;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchSeating;
import com.uncreated.civilized.core.building.entity.behaviour.church.NewChurchEvent;
import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.settlement.festival.Festival;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import net.minecraft.util.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.schedule.Activity;

public class SermonOrchestrator implements ChurchEventOrchestrator {

   // morning service should be before most citizens work starts (morning shift starts at 7am)
   public static final int SERMON_TIME = WorkShift.CLOCK_6AM + 2 * 20;

   public static final int LATEST_POSSIBLE_SERMON_TIME = WorkShift.CLOCK_7AM;

   private final ChurchBehaviour churchBehaviour;

   public SermonOrchestrator(ChurchBehaviour churchBehaviour) {
      this.churchBehaviour = churchBehaviour;
   }

   public static int maxCongregation(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return 24;
      if (upgradeLevel == 2)
         return 16;
      return 10;
   }

   @Override
   public Optional<NewChurchEvent> tryStart(ServerLevel level, long gameTime, long dayTime) {
      long day = dayTime / 24000;
      long todayTime = dayTime % 24000;
      if (todayTime < SERMON_TIME || todayTime >= LATEST_POSSIBLE_SERMON_TIME
            || churchBehaviour.state().getLastSermonDay() == day)
         return Optional.empty();

      if (isFestivalUnderway())
         return Optional.empty();

      Optional<CivilizedVillager> priest = churchBehaviour.findAvailablePriest();
      if (priest.isEmpty())
         return Optional.empty();

      List<CivilizedVillager> candidates = findSermonCandidates(level, priest.get());
      if (candidates.isEmpty())
         return Optional.empty();

      Optional<ChurchSeating> seating =
            ChurchSeating.findCongregationSeating(churchBehaviour.getBuilding().getBounds(), level);
      if (seating.isEmpty())
         return Optional.empty();

      int capacity =
            Math.min(maxCongregation(churchBehaviour.getBuilding().getUpgradeLevel()), seating.get().seats().size());
      List<UUID> invited = candidates.stream().limit(capacity).map(CivilizedVillager::getVillagerId).toList();

      ActiveSermon churchEvent = new ActiveSermon(priest.get().getVillagerId(), invited, gameTime);
      churchBehaviour.state().setLastSermonDay(day);
      return Optional.of(new NewChurchEvent(churchEvent, seating.get()));
   }

   /** Idle citizens who haven't been to a sermon recently, in the order they should be invited. */
   private List<CivilizedVillager> findSermonCandidates(ServerLevel level, CivilizedVillager priest) {
      List<CivilizedVillager> candidates = new ArrayList<>();
      for (CivilizedVillager citizen : LoadedVillagers
            .matching(ServerVillagerStore.INSTANCE.getCitizens(churchBehaviour.getBuilding().getSettlementId()))) {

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

   private boolean isFestivalUnderway() {
      return ServerSettlementsStore.INSTANCE.find(churchBehaviour.getBuilding().getSettlementId())
            .filter(settlement -> Festival.isUnderway(settlement.getState()))
            .isPresent();
   }
}
