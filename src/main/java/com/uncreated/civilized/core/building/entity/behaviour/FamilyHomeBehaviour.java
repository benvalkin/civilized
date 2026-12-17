package com.uncreated.civilized.core.building.entity.behaviour;

import java.util.ArrayList;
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

      // copied for safety, because replicating changes updates the store's index that this set comes from
      // TODO/TECHDEBT: maybe returning the index should rather return a list copy? It means that the store's indices
      // are not actually immutable. You shouldn't have to manually copy the result set at all.
      List<VillagerInfo> occupants =
            new ArrayList<>(ServerVillagerStore.INSTANCE.getOccupants(getBuilding().getBuildingId()));

      List<CivilizedVillager> loadedAdults =
            LoadedVillagers.matching(occupants).stream().filter(v -> !v.getInfo().isChild()).toList();
      if (loadedAdults.isEmpty())
         return; // no social advancement if the home has no adults

      int householdSocialClass = alignSocialClasses(occupants);
      HouseholdMoodValues adultMoodValues = calculateAverageMoodValues(loadedAdults, occupants);

      MoodLevel avgMoodLevel = MoodLevel.fromMoodValue(adultMoodValues.avgMood);

      float newSocialDevelopmentPoints = adultMoodValues.avgSocialDevelopmentPoints;

      if (avgMoodLevel == MoodLevel.HAPPY && householdSocialClass < VillagerInfo.MAX_SOCIAL_CLASS_LEVEL) {
         newSocialDevelopmentPoints++;
      } else if (avgMoodLevel == MoodLevel.AGITATED || avgMoodLevel == MoodLevel.UNHAPPY) {
         newSocialDevelopmentPoints--;
      }

      newSocialDevelopmentPoints = Math.clamp(newSocialDevelopmentPoints, 0, 100);
      boolean advanceToNextClass = newSocialDevelopmentPoints == VillagerInfo.MAX_SOCIAL_DEVELOPMENT_POINTS;

      for (VillagerInfo occupant : occupants) {
         if (occupant.getSocialDevelopmentPoints() != newSocialDevelopmentPoints || advanceToNextClass) {
            occupant.setSocialDevelopmentPoints(newSocialDevelopmentPoints);
            if (advanceToNextClass)
               advanceSocialClass(occupant);

            ServerVillagerStore.INSTANCE.replicateChange(occupant, StoreOperation.UPDATE);
            ServerVillagerStore.INSTANCE.setDirty();
         }
      }
   }

   private void advanceSocialClass(VillagerInfo villagerInfo) {
      villagerInfo.setSocialDevelopmentPoints(0);
      if (villagerInfo.getSocialClass() == VillagerInfo.MAX_SOCIAL_CLASS_LEVEL)
         return;

      villagerInfo.setSocialClass(villagerInfo.getSocialClass() + 1);
   }

   /**
    * Updates all specified {@code occupants} to the highest social class of the adults among them.
    *
    * @return the household's new social class
    */
   private int alignSocialClasses(List<VillagerInfo> occupants) {
      int householdSocialClass = 1;
      for (VillagerInfo occupant : occupants) {
         if (!occupant.isChild())
            householdSocialClass = Math.max(householdSocialClass, occupant.getSocialClass());
      }

      for (VillagerInfo occupant : occupants) {
         if (occupant.getSocialClass() >= householdSocialClass)
            continue;

         occupant.setSocialClass(householdSocialClass);
         if (!occupant.isChild())
            occupant.setSocialDevelopmentPoints(0);
         ServerVillagerStore.INSTANCE.replicateChange(occupant, StoreOperation.UPDATE);
         ServerVillagerStore.INSTANCE.setDirty();
      }
      return householdSocialClass;
   }

   private HouseholdMoodValues calculateAverageMoodValues(
         List<CivilizedVillager> loadedAdults,
         List<VillagerInfo> occupants) {
      float totalMood = 0;
      int nLoadAdults = loadedAdults.size();
      for (CivilizedVillager adult : loadedAdults)
         totalMood += adult.getMood().currentMood();

      float totalSocialDevelopmentPoints = 0;
      int nAdults = 0;
      for (VillagerInfo occupant : occupants) {
         if (occupant.isChild())
            continue;
         totalSocialDevelopmentPoints += occupant.getSocialDevelopmentPoints();
         nAdults++;
      }

      return new HouseholdMoodValues(Math.round(totalMood / nLoadAdults), totalSocialDevelopmentPoints / nAdults);
   }

   private record HouseholdMoodValues(int avgMood, float avgSocialDevelopmentPoints) {

   }
}
