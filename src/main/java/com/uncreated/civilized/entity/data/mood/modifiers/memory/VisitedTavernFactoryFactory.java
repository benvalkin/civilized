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
import net.minecraft.world.entity.schedule.Activity;

public class VisitedTavernFactoryFactory extends MemoryMoodModifierFactory implements IIntervalCheckMemory {
   public VisitedTavernFactoryFactory() {
      super("enjoyed_tavern");
   }

   public ActiveMemoryMoodModifier create(Building tavern, long currentDayTime) {

      int upgradeLevel = tavern.getUpgradeLevel();
      return switch (upgradeLevel) {
      case 2 -> create(
            new CreateMemoryParams(
                  moodFromTavernLevel(upgradeLevel),
                  0.5f,
                  Component.translatable("villager.mood.modifier.enjoyed_tavern.great"),
                  Component.translatable("villager.mood.modifier.enjoyed_tavern.great.description")),
            currentDayTime);
      case 3 -> create(
            new CreateMemoryParams(
                  moodFromTavernLevel(upgradeLevel),
                  0.5f,
                  Component.translatable("villager.mood.modifier.enjoyed_tavern.amazing"),
                  Component.translatable("villager.mood.modifier.enjoyed_tavern.amazing.description")),
            currentDayTime);
      default -> create(
            new CreateMemoryParams(
                  moodFromTavernLevel(upgradeLevel),
                  0.5f,
                  Component.translatable("villager.mood.modifier.enjoyed_tavern.decent"),
                  Component.translatable("villager.mood.modifier.enjoyed_tavern.decent.description")),
            currentDayTime);
      };
   }

   public int moodFromTavernLevel(int upgradeLevel) {
      if (upgradeLevel >= 3)
         return 16;
      if (upgradeLevel == 2)
         return 12;
      return 8;
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {

      Optional<Building> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.getOnPos(), villager.level());

      if (enclosingBuilding.isEmpty())
         return Optional.empty();

      if (!enclosingBuilding.get().getBuildingType().is(BuildingTypes.TAVERN))
         return Optional.empty();

      if (!villager.getBrain().isActive(Activity.IDLE))
         return Optional.empty();

      return Optional.of(create(enclosingBuilding.get(), dayTime));
   }
}
