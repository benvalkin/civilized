package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.schedule.Activity;

public class VisitedChurchFactoryFactory extends MemoryMoodModifierFactory implements IIntervalCheckMemory {
   public VisitedChurchFactoryFactory() {
      super("visited_church");
   }

   public ActiveMemoryMoodModifier create(Building church, long currentDayTime) {
      // todo: add support for leveled building name translations: L1 -> "Chapel" L2 -> "Church" L3 -> "Cathedral"
      MutableComponent buildingName = church.getBuildingType().translation();

      return create(
            new CreateMemoryParams(
                  moodFromChurchLevel(church.getUpgradeLevel()),
                  1,
                  Component.translatable("villager.mood.modifier.visited_church", buildingName),
                  Component.translatable("villager.mood.modifier.visited_church.description", buildingName)),
            currentDayTime);
   }

   public int moodFromChurchLevel(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return 10;
      if (upgradeLevel == 2)
         return 7;
      return 5;
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {
      if (!villager.getBrain().isActive(Activity.IDLE))
         return Optional.empty();

      Optional<Building> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.getOnPos(), villager.level());

      if (enclosingBuilding.isEmpty() || !enclosingBuilding.get().getBuildingType().is(BuildingTypes.CHURCH))
         return Optional.empty();

      return Optional.of(create(enclosingBuilding.get(), dayTime));
   }
}
