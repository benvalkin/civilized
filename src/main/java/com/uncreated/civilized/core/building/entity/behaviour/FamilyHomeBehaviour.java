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

   private static final int SOCIAL_DEVELOPMENT_INTERVAL_TICKS = 30 * 20;

   public FamilyHomeBehaviour(LoadedBuilding entity) {
      super(entity);
   }

   @Override
   public void serverTick(ServerLevel level, long gameTime, long dayTime) {

      // staggered so that homes don't all update on the same tick
      if ((gameTime + getBuilding().getBuildingId().hashCode()) % SOCIAL_DEVELOPMENT_INTERVAL_TICKS != 0)
         return;

      long todayTime = dayTime % 24000;
      if (WorkShift.DEFAULT.isRestTime(todayTime))
         return; // social class does not develop at night

      List<CivilizedVillager> residents =
            LoadedVillagers.matching(ServerVillagerStore.INSTANCE.getOccupants(getBuilding().getBuildingId()));
      List<CivilizedVillager> adults = residents.stream().filter(v -> !v.getInfo().isChild()).toList();
      if (adults.isEmpty())
         return; // no social advancement if the home has no adults

      int householdSocialClass = alignSocialClasses(residents, adults);
      HouseholdMoodValues adultMoodValues = calculateAverageMoodValues(adults);

      MoodLevel avgMoodLevel = MoodLevel.fromMoodValue(adultMoodValues.avgMood);

      float newSocialDevelopmentPoints = adultMoodValues.avgSocialDevelopmentPoints;

      if (avgMoodLevel == MoodLevel.HAPPY && householdSocialClass < VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) {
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

   /**
    * Updates all specified {@code residents} to the highest social class of all the adults in the provided set.
    *
    * @return the household's new social class
    */
   private int alignSocialClasses(List<CivilizedVillager> residents, List<CivilizedVillager> adults) {
      int householdSocialClass = 1;
      for (CivilizedVillager adult : adults)
         householdSocialClass = Math.max(householdSocialClass, adult.getInfo().getSocialClass());

      for (CivilizedVillager resident : residents) {
         VillagerInfo villagerInfo = resident.getInfo();
         if (villagerInfo.getSocialClass() >= householdSocialClass)
            continue;

         villagerInfo.setSocialClass(householdSocialClass);
         if (!villagerInfo.isChild())
            resident.getMood().setSocialDevelopmentPoints(0);
         ServerVillagerStore.INSTANCE.replicateChange(villagerInfo, StoreOperation.UPDATE);
         ServerVillagerStore.INSTANCE.setDirty();
      }
      return householdSocialClass;
   }

   private HouseholdMoodValues calculateAverageMoodValues(List<CivilizedVillager> villagers) {
      int n = villagers.size();
      float totalMood = 0;
      float totalSocialDevelopmentPoints = 0;

      for (CivilizedVillager villager : villagers) {
         totalMood += villager.getMood().currentMood();
         totalSocialDevelopmentPoints += villager.getMood().socialDevelopmentPoints();
      }

      return new HouseholdMoodValues(Math.round(totalMood / n), totalSocialDevelopmentPoints / n);
   }

   private record HouseholdMoodValues(int avgMood, float avgSocialDevelopmentPoints) {

   }
}
