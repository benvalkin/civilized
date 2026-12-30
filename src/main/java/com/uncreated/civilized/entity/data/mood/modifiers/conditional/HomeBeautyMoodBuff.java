package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.core.beauty.BeautyLevel;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class HomeBeautyMoodBuff extends ConditionalMoodModifier {

   public HomeBeautyMoodBuff() {
      super("home_beauty");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (!villager.getInfo().getNpcRole().is(VillagerNpcRoles.CITIZEN))
         return ActiveMoodModifier.none();

      Optional<Building> home = ServerBuildingsStore.INSTANCE.find(villager.getInfo().getHomeBuildingId());
      if (home.isEmpty())
         return ActiveMoodModifier.none();

      // villagers staying in e.g. the town hall don't have a home of their own to be proud of
      boolean isResidence =
            home.get().getBuildingType().isFamilyResidence() || home.get().getBuildingType().isWorkerResidence();
      if (!isResidence)
         return ActiveMoodModifier.none();

      Float lastKnownBeauty = home.get().getLastKnownBeauty();
      if (lastKnownBeauty == null)
         return ActiveMoodModifier.none();

      BeautyLevel beautyLevel = BeautyLevel.fromBeautyValue(lastKnownBeauty);
      int mood = moodForHomeBeauty(beautyLevel);
      if (mood == 0)
         return ActiveMoodModifier.none();

      String translationKey = "villager.mood.modifier.home_beauty." + beautyLevel.name().toLowerCase();
      return ActiveMoodModifier.of(
            key,
            mood,
            Component.translatable(translationKey),
            Component.translatable(translationKey + ".description"));
   }

   private static int moodForHomeBeauty(BeautyLevel beautyLevel) {
      return switch (beautyLevel) {
      case BREATHTAKING -> 10;
      case BEAUTIFUL -> 6;
      case CHARMING -> 3;
      default -> 0;
      };
   }
}
