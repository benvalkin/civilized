package com.uncreated.civilized.core.recruitment;

import static com.uncreated.civilized.core.dialogue.DialogueLines.text;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import org.jetbrains.annotations.NotNull;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingStore;
import com.uncreated.civilized.core.building.BuildingType;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.util.BuildingUtil;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.VillagerStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;

public final class SettlementAttractiveness {

   private static final String SOURCES_FILE = "recruitment/attractiveness";

   private static final int PER_TOWN_HALL_LEVEL = 5;
   private static final int JOBS_AVAILABLE = 5;
   private static final int TAVERN = 8;
   private static final int CHURCH = 8;
   private static final int INN = 5;
   private static final int CITIZENS_PER_POINT = 2;
   private static final int MAX_FROM_POPULATION = 20;
   private static final int MAX_FROM_HAPPY_CITIZENS = 15;
   private static final int MAX_FROM_UNHAPPY_CITIZENS = -20;

   private SettlementAttractiveness() {
   }

   public static List<AttractivenessSource> compute(
         UUID settlementId,
         BuildingStore buildingStore,
         VillagerStore villagerStore) {
      List<AttractivenessSource> sources = new ArrayList<>();

      Set<Building> buildings = buildingStore.findForSettlement(settlementId);

      addIfPresent(
            buildings,
            sources,
            BuildingTypes.TOWN_HALL,
            b -> new AttractivenessSource(
                  text(SOURCES_FILE, "town_hall", b.getUpgradeLevel()),
                  b.getUpgradeLevel() * PER_TOWN_HALL_LEVEL));

      if (BuildingUtil.findUnoccupiedWorksite(settlementId, BuildingType::isWorkBuilding, buildingStore, villagerStore)
            .isPresent())
         sources.add(source("jobs_available", JOBS_AVAILABLE));

      addIfPresent(buildings, sources, BuildingTypes.TAVERN, b -> source("tavern", TAVERN));
      addIfPresent(buildings, sources, BuildingTypes.CHURCH, b -> source("church", CHURCH));
      addIfPresent(buildings, sources, BuildingTypes.INN, b -> source("inn", INN));

      Set<VillagerInfo> citizens = villagerStore.getCitizens(settlementId);
      int fromPopulation = Math.min(citizens.size() / CITIZENS_PER_POINT, MAX_FROM_POPULATION);
      if (fromPopulation > 0)
         sources.add(new AttractivenessSource(text(SOURCES_FILE, "population", citizens.size()), fromPopulation));

      CitizenMoodStats result = countHappyUnhappyCitizens(villagerStore, citizens);

      int happyCitizensImpression = Math.min(Math.round(result.happyCitizens * 1.5f), MAX_FROM_HAPPY_CITIZENS);
      if (happyCitizensImpression > 0) {
         sources.add(
               new AttractivenessSource(
                     text(SOURCES_FILE, "happy_citizens", result.happyCitizens),
                     happyCitizensImpression));
      }
      int unhappyCitizensImpression = Math.max(Math.round(-result.unhappyCitizens * 2f), MAX_FROM_UNHAPPY_CITIZENS);
      if (unhappyCitizensImpression < 0)
         sources.add(
               new AttractivenessSource(
                     text(SOURCES_FILE, "unhappy_citizens", result.unhappyCitizens),
                     unhappyCitizensImpression));

      return sources;
   }

   private static @NotNull SettlementAttractiveness.CitizenMoodStats countHappyUnhappyCitizens(
         VillagerStore villagerStore,
         Set<VillagerInfo> citizens) {
      int happyCitizens = 0;
      int unhappyCitizens = 0;
      for (CivilizedVillager citizen : villagerStore.findLoaded(citizens)) {
         if (citizen.getInfo().isChild())
            continue;

         MoodLevel moodLevel = citizen.getMood().currentMoodLevel();
         if (moodLevel == MoodLevel.HAPPY)
            happyCitizens++;
         else if (moodLevel == MoodLevel.UNHAPPY)
            unhappyCitizens++;
      }
      return new CitizenMoodStats(
            happyCitizens,
            unhappyCitizens,
            happyCitizens / (float) citizens.size(),
            unhappyCitizens / (float) citizens.size());
   }

   private record CitizenMoodStats(int happyCitizens, int unhappyCitizens, float happyCitizensPercent,
         float unhappyCitizensPercent) {
   }

   public static int total(List<AttractivenessSource> sources) {
      int total = 0;
      for (AttractivenessSource source : sources)
         total += source.value();
      return total;
   }

   private static void addIfPresent(
         Set<Building> buildings,
         List<AttractivenessSource> sources,
         BuildingType type,
         Function<Building, AttractivenessSource> createSource) {
      for (Building building : buildings) {
         if (building.getBuildingType().is(type)) {
            sources.add(createSource.apply(building));
            return;
         }
      }
   }

   public static AttractivenessSource source(String name, int value) {
      return new AttractivenessSource(text(SOURCES_FILE, name), value);
   }
}
