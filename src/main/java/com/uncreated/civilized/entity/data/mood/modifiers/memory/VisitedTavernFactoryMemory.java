package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.network.chat.Component;

public class VisitedTavernFactoryMemory extends MemoryMoodModifierFactory implements IIntervalCheckMemory {
   public VisitedTavernFactoryMemory(
         String key,
         int value,
         Component headline,
         Component description,
         float daysToExpire) {
      super(key, value, headline, description, daysToExpire);
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {

      Optional<Building> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.getOnPos(), villager.level());
      if (enclosingBuilding.isPresent() && enclosingBuilding.get().getBuildingType().is(BuildingTypes.TAVERN)) {
         return Optional.of(switch (enclosingBuilding.get().getUpgradeLevel()) {
         case 2 -> create(
               dayTime,
               12,
               Component.translatable("villager.mood.modifier.enjoyed_tavern.great"),
               Component.translatable("villager.mood.modifier.enjoyed_tavern.great.description"));
         case 3 -> create(
               dayTime,
               16,
               Component.translatable("villager.mood.modifier.enjoyed_tavern.amazing"),
               Component.translatable("villager.mood.modifier.enjoyed_tavern.amazing.description"));
         default -> create(dayTime);
         });
      }

      return Optional.empty();
   }
}
