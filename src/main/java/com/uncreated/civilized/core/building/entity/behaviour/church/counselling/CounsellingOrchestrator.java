package com.uncreated.civilized.core.building.entity.behaviour.church.counselling;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventOrchestrator;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchSeating;
import com.uncreated.civilized.core.building.entity.behaviour.church.NewChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.sermon.SermonOrchestrator;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.util.CooldownTracker;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.schedule.Activity;

public class CounsellingOrchestrator implements ChurchEventOrchestrator {

   /** Counted from when the villager is called, so this includes the walk to church and the session itself. */
   private static final int TICKS_BETWEEN_SESSIONS = 2 * 60 * 20;
   /** Stops a villager who can't get to the church, or keeps being interrupted, from holding up everyone else. */
   private static final Duration SAME_VILLAGER_COOLDOWN = Duration.of(5, ChronoUnit.MINUTES);

   private final ChurchBehaviour churchBehaviour;
   private final CooldownTracker<UUID> recentlyCalled = new CooldownTracker<>();
   private long nextSessionTime;

   public CounsellingOrchestrator(ChurchBehaviour churchBehaviour) {
      this.churchBehaviour = churchBehaviour;
   }

   @Override
   public Optional<NewChurchEvent> tryStart(ServerLevel level, long gameTime, long dayTime) {
      // the priest needs to be free for the morning sermon
      if (gameTime < nextSessionTime || dayTime % 24000 < SermonOrchestrator.LATEST_POSSIBLE_SERMON_TIME)
         return Optional.empty();

      Optional<CivilizedVillager> priest = churchBehaviour.findAvailablePriest();
      if (priest.isEmpty())
         return Optional.empty();

      Optional<CivilizedVillager> villager = findUnhappiestVillager(level, priest.get(), gameTime);
      if (villager.isEmpty())
         return Optional.empty();

      Optional<ChurchSeating> seating =
            ChurchSeating.findCongregationSeating(churchBehaviour.getBuilding().getBounds(), level);
      if (seating.isEmpty())
         return Optional.empty();

      nextSessionTime = gameTime + TICKS_BETWEEN_SESSIONS;
      recentlyCalled.startCooldown(villager.get().getVillagerId(), SAME_VILLAGER_COOLDOWN, gameTime);

      ActiveCounselling counselling =
            new ActiveCounselling(priest.get().getVillagerId(), villager.get().getVillagerId(), gameTime);
      return Optional.of(new NewChurchEvent(counselling, seating.get()));
   }

   private Optional<CivilizedVillager> findUnhappiestVillager(
         ServerLevel level,
         CivilizedVillager priest,
         long gameTime) {
      @Nullable
      CivilizedVillager unhappiest = null;
      for (CivilizedVillager citizen : LoadedVillagers
            .matching(ServerVillagerStore.INSTANCE.getCitizens(churchBehaviour.getBuilding().getSettlementId()))) {

         if (citizen == priest || citizen.level() != level)
            continue;

         if (!needsCounselling(citizen) || !canBeCalledAway(citizen))
            continue;

         if (recentlyCalled.hasCooldown(citizen.getVillagerId(), gameTime))
            continue;

         if (unhappiest == null || citizen.getMood().currentMood() < unhappiest.getMood().currentMood())
            unhappiest = citizen;
      }
      return Optional.ofNullable(unhappiest);
   }

   private boolean needsCounselling(CivilizedVillager citizen) {
      MoodLevel mood = citizen.getMood().currentMoodLevel();
      return mood != MoodLevel.HAPPY && mood != MoodLevel.CONTENT
            && !citizen.getMood().hasMemory(MoodModifiers.Memory.COUNSELLED);
   }

   private boolean canBeCalledAway(CivilizedVillager citizen) {
      return citizen.getBrain().isActive(Activity.IDLE) || citizen.getBrain().isActive(Activity.WORK)
            || citizen.isOnStrike();
   }
}
