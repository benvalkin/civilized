package com.uncreated.civilized.core.building.entity.behaviour;

import java.util.List;

import com.uncreated.civilized.core.StoreOperation;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.core.villagerinfo.ServerVillagerStore;
import com.uncreated.civilized.core.villagerinfo.VillagerInfo;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.MoodLevel;
import net.minecraft.server.level.ServerLevel;

public class FamilyHomeBehaviour extends BuildingBehaviour {
   public FamilyHomeBehaviour(LoadedBuilding entity) {
      super(entity);
   }

   @Override
   public void serverTick(ServerLevel level, long gameTime, long dayTime) {

      // todo: add 30 second tick gate

      long todayTime = dayTime % 24000;
      if (WorkShift.DEFAULT.isRestTime(todayTime))
         return; // social class does not develop at night

      List<CivilizedVillager> residents =
            LoadedVillagers.matching(ServerVillagerStore.INSTANCE.getOccupants(getBuilding().getBuildingId()));
      List<CivilizedVillager> adults = residents.stream().filter(v -> !v.getInfo().isChild()).toList();

      HouseholdMoodValues adultMoodValues = calculateAverageMoodValues(adults);

      MoodLevel avgMoodLevel = MoodLevel.fromMoodValue(adultMoodValues.avgMood);

      float newSocialDevelopmentPoints = adultMoodValues.avgSocialDevelopmentPoints;

      if (avgMoodLevel == MoodLevel.HAPPY
            && adultMoodValues.householdSocialClass < VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) {
         newSocialDevelopmentPoints++;
      } else if (avgMoodLevel == MoodLevel.AGITATED || avgMoodLevel == MoodLevel.UNHAPPY) {
         newSocialDevelopmentPoints--;
      }

      newSocialDevelopmentPoints = Math.clamp(newSocialDevelopmentPoints, 0, 100);

      for (CivilizedVillager resident : residents) {
         resident.getMood().setSocialDevelopmentPoints(newSocialDevelopmentPoints);

         if (newSocialDevelopmentPoints == 100) {
            advanceSocialClass(resident);
         }
      }
   }

   private void advanceSocialClass(CivilizedVillager resident) {
      resident.getMood().setSocialDevelopmentPoints(0);
      VillagerInfo villagerInfo = ServerVillagerStore.INSTANCE.get(resident.getVillagerId());
      if (villagerInfo.getSocialClass() == VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return;

      villagerInfo.setSocialClass(villagerInfo.getSocialClass() + 1);
      ServerVillagerStore.INSTANCE.replicateChange(villagerInfo, StoreOperation.UPDATE);
      ServerVillagerStore.INSTANCE.setDirty();
   }

   private HouseholdMoodValues calculateAverageMoodValues(List<CivilizedVillager> villagers) {
      int n = villagers.size();
      if (n == 0) {
         return new HouseholdMoodValues(0, 0, 1);
      }

      float totalMood = 0;
      float totalSocialDevelopmentPoints = 0;

      for (CivilizedVillager villager : villagers) {
         totalMood += villager.getMood().currentMood();
         totalSocialDevelopmentPoints += villager.getMood().socialDevelopmentPoints();
      }

      return new HouseholdMoodValues(
            Math.round(totalMood / n),
            totalSocialDevelopmentPoints / n,
            villagers.getFirst().getInfo().getSocialClass());
   }

   private record HouseholdMoodValues(int avgMood, float avgSocialDevelopmentPoints, int householdSocialClass) {

   }
}
