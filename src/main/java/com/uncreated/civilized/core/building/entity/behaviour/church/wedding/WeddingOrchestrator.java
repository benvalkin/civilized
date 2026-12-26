package com.uncreated.civilized.core.building.entity.behaviour.church.wedding;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.UUID;

import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventOrchestrator;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchSeating;
import com.uncreated.civilized.core.building.entity.behaviour.church.NewChurchEvent;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.Gender;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;

import net.minecraft.server.level.ServerLevel;

public class WeddingOrchestrator implements ChurchEventOrchestrator {

   // ideal wedding is 4pm as there is not usually anyone sleeping at this time
   private static final int WEDDING_TIME = WorkShift.CLOCK_4PM;
   private static final int LATEST_POSSIBLE_WEDDING_TIME = WorkShift.CLOCK_6PM;

   private static final int COUPLE_MIN_DAYS_TOGETHER = 7;
   private static final int DAILY_WEDDING_CHANCE_PERCENT = 10;

   private final ChurchBehaviour churchBehaviour;

   public WeddingOrchestrator(ChurchBehaviour churchBehaviour) {
      this.churchBehaviour = churchBehaviour;
   }

   private record Couple(CivilizedVillager wife, CivilizedVillager husband) {
   }

   @Override
   public Optional<NewChurchEvent> tryStart(ServerLevel level, long gameTime, long dayTime) {
      long todayTime = dayTime % 24000;
      if (todayTime < WEDDING_TIME || todayTime >= LATEST_POSSIBLE_WEDDING_TIME)
         return Optional.empty();

      Optional<CivilizedVillager> priest = churchBehaviour.findAvailablePriest();
      if (priest.isEmpty())
         return Optional.empty();

      Collection<VillagerInfo> citizens =
            ServerVillagerStore.INSTANCE.getCitizens(churchBehaviour.getBuilding().getSettlementId());

      Optional<Couple> couple = findCoupleToMarry(citizens, priest.get(), level, dayTime);
      if (couple.isEmpty())
         return Optional.empty();

      Optional<ChurchSeating> seating =
            ChurchSeating.findCongregationSeating(churchBehaviour.getBuilding().getBounds(), level);
      if (seating.isEmpty() || seating.get().seats().size() < ActiveWedding.COUPLE_SIZE)
         return Optional.empty();

      int maxGuests = seating.get().seats().size() - ActiveWedding.COUPLE_SIZE;
      List<UUID> guestIds =
            findGuests(citizens, couple.get(), priest.get(), level).stream()
                  .limit(maxGuests)
                  .map(CivilizedVillager::getVillagerId)
                  .toList();

      ActiveWedding wedding =
            new ActiveWedding(
                  priest.get().getVillagerId(),
                  couple.get().wife().getVillagerId(),
                  couple.get().husband().getVillagerId(),
                  guestIds,
                  gameTime);
      return Optional.of(new NewChurchEvent(wedding, seating.get()));
   }

   private Optional<Couple> findCoupleToMarry(
         Collection<VillagerInfo> citizens,
         CivilizedVillager priest,
         ServerLevel level,
         long dayTime) {
      for (CivilizedVillager wife : LoadedVillagers.matching(citizens)) {
         VillagerInfo info = wife.getInfo();
         // only looking at the women means that each couple is checked once
         if (info.getGender() != Gender.FEMALE || !info.isTaken() || info.isMarried())
            continue;

         if (!haveBeenTogetherLongEnough(info, dayTime))
            continue;

         if (!rollTodaysChance(info, dayTime))
            continue;

         Optional<CivilizedVillager> husband = LoadedVillagers.find(info.getPartnerId());
         if (husband.isEmpty() || !citizens.contains(husband.get().getInfo()))
            continue;

         if (wife == priest || husband.get() == priest)
            continue; // the priest can't marry themselves

         if (isReadyToMarry(wife, level) && isReadyToMarry(husband.get(), level))
            return Optional.of(new Couple(wife, husband.get()));
      }
      return Optional.empty();
   }

   private static boolean haveBeenTogetherLongEnough(VillagerInfo partner, long dayTime) {
      Long startDayTime = partner.getRelationshipStartDayTime();
      // couples who got together before this was being recorded have waited long enough
      return startDayTime == null || dayTime - startDayTime >= COUPLE_MIN_DAYS_TOGETHER * 24000L;
   }

   private static boolean rollTodaysChance(VillagerInfo wife, long dayTime) {
      // This method is called many times a day, so the roll is seeded by the couple and the day in order to always give
      // the same answer until tomorrow.
      long day = dayTime / 24000;
      // unlike Random, this gives unrelated results for similar seeds, i.e. for one day and the next
      SplittableRandom todaysRandom = new SplittableRandom(wife.lifetimeSeed() + day);
      return todaysRandom.nextInt(100) < DAILY_WEDDING_CHANCE_PERCENT;
   }

   private boolean isReadyToMarry(CivilizedVillager partner, ServerLevel level) {
      MoodLevel mood = partner.getMood().currentMoodLevel();
      boolean isHappyEnough = mood == MoodLevel.HAPPY || mood == MoodLevel.CONTENT;
      return isHappyEnough && partner.level() == level && churchBehaviour.canBeCalledAway(partner);
   }

   private List<CivilizedVillager> findGuests(
         Collection<VillagerInfo> citizens,
         Couple couple,
         CivilizedVillager priest,
         ServerLevel level) {
      List<CivilizedVillager> guests = new ArrayList<>();
      for (CivilizedVillager citizen : LoadedVillagers.matching(citizens)) {
         if (citizen == couple.wife() || citizen == couple.husband() || citizen == priest)
            continue;

         boolean isFamily =
               citizen.getInfo().isCloseFamilyOf(couple.wife().getInfo())
                     || citizen.getInfo().isCloseFamilyOf(couple.husband().getInfo());
         // at the moment, only family is invited to the wedding
         if (isFamily && citizen.level() == level && churchBehaviour.canBeCalledAway(citizen))
            guests.add(citizen);
      }
      return guests;
   }
}
