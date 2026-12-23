package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.schedule.Activity;

public class VisitedTavernFactoryMemory extends MemoryMoodModifierFactory implements IIntervalCheckMemory {
   public VisitedTavernFactoryMemory(
         String key,
         int value,
         Component headline,
         Component description,
         float daysToExpire) {
      super(key, value, headline, description, daysToExpire);
   }

   public int moodFromTavernLevel(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return 16;
      if (upgradeLevel == 2)
         return 12;
      return value();
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {

      Optional<Building> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.getOnPos(), villager.level());

      if (enclosingBuilding.isEmpty())
         return Optional.empty();

      if (!enclosingBuilding.get().getBuildingType().is(BuildingTypes.TAVERN))
         return Optional.empty();

      if (villager.getBrain().isActive(Activity.IDLE))
         return Optional.empty();

      int upgradeLevel = enclosingBuilding.get().getUpgradeLevel();
      return Optional.of(switch (upgradeLevel) {
         case 2 -> create(
                 dayTime,
                 moodFromTavernLevel(upgradeLevel),
                 Component.translatable("villager.mood.modifier.enjoyed_tavern.great"),
                 Component.translatable("villager.mood.modifier.enjoyed_tavern.great.description"));
         case 3 -> create(
                 dayTime,
                 moodFromTavernLevel(upgradeLevel),
                 Component.translatable("villager.mood.modifier.enjoyed_tavern.amazing"),
                 Component.translatable("villager.mood.modifier.enjoyed_tavern.amazing.description"));
         default -> create(dayTime);
      });
   }
}
