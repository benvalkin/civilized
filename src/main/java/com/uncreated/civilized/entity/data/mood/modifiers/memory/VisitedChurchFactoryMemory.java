package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.schedule.Activity;

public class VisitedChurchFactoryMemory extends MemoryMoodModifierFactory implements IIntervalCheckMemory {
   public VisitedChurchFactoryMemory(
         String key,
         int value,
         Component headline,
         Component description,
         float daysToExpire) {
      super(key, value, headline, description, daysToExpire);
   }

   public int moodFromChurchLevel(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return 10;
      if (upgradeLevel == 2)
         return 7;
      return value();
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {
      if (!villager.getBrain().isActive(Activity.IDLE))
         return Optional.empty();

      Optional<Building> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.getOnPos(), villager.level());

      if (enclosingBuilding.isEmpty() || !enclosingBuilding.get().getBuildingType().is(BuildingTypes.CHURCH))
         return Optional.empty();

      // todo: add support for leveled building name translations: L1 -> "Chapel" L2 -> "Church" L3 -> "Cathedral"
      MutableComponent buildingName = enclosingBuilding.get().getBuildingType().translation();

      return Optional.of(
            create(
                  dayTime,
                  moodFromChurchLevel(enclosingBuilding.get().getUpgradeLevel()),
                  Component.translatable("villager.mood.modifier.visited_church", buildingName),
                  Component.translatable("villager.mood.modifier.visited_church.description", buildingName)));
   }
}
