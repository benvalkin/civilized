package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class HomeLevelMoodBuff extends ConditionalMoodModifier {
   private static final int COMFORTABLE_HOME_MOOD = 8;
   private static final int WEALTHY_HOME_MOOD = 15;

   /** The mood that living in a family home of this level gives its residents. */
   public static int moodForHomeLevel(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return WEALTHY_HOME_MOOD;
      if (upgradeLevel == 2)
         return COMFORTABLE_HOME_MOOD;
      return 0;
   }

   public HomeLevelMoodBuff() {
      super("home_level");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (!villager.getInfo().getNpcRole().is(VillagerNpcRoles.CITIZEN))
         return ActiveMoodModifier.none();

      Optional<Building> home = ServerBuildingsStore.INSTANCE.find(villager.getInfo().getHomeBuildingId());
      // only family homes count, since an upgraded barracks or town hall is still not much of a home
      if (home.isEmpty() || !home.get().getBuildingType().isFamilyResidence())
         return ActiveMoodModifier.none();

      if (home.get().getUpgradeLevel() >= 3)
         return ActiveMoodModifier.of(
               key,
               WEALTHY_HOME_MOOD,
               Component.translatable("villager.mood.modifier.home_level.wealthy"),
               Component.translatable("villager.mood.modifier.home_level.wealthy.description"));
      if (home.get().getUpgradeLevel() == 2)
         return ActiveMoodModifier.of(
               key,
               COMFORTABLE_HOME_MOOD,
               Component.translatable("villager.mood.modifier.home_level.comfortable"),
               Component.translatable("villager.mood.modifier.home_level.comfortable.description"));

      return ActiveMoodModifier.none();
   }
}
