package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import org.jspecify.annotations.NonNull;
import com.uncreated.civilized.core.beauty.BeautyLevel;
import com.uncreated.civilized.core.beauty.BeautyMap;
import com.uncreated.civilized.core.beauty.BuildingBeauty;
import com.uncreated.civilized.core.beauty.RoomBeauty;
import com.uncreated.civilized.core.beauty.ServerBeauty;
import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.bounds.detection.BoundsDetector;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

public class SurroundingsMemoryFactory extends MemoryMoodModifierFactory implements IAutoStartMemory {

   public SurroundingsMemoryFactory() {
      super("surroundings");
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {

      if (villager.isSleeping())
         return Optional.empty();

      ServerLevel level = (ServerLevel) villager.level();
      BlockPos pos = villager.blockPosition();
      BeautyMap beautyMap = ServerBeauty.get(level);

      if (!BoundsDetector.isOutside(level, pos)) {
         Optional<Optional<ActiveMemoryMoodModifier>> memory =
               tryCreateBeautyMemory(villager, dayTime, beautyMap, level, pos);
         if (memory.isPresent())
            return memory.get();
      }

      float outdoorBeauty = beautyMap.getOutdoorBeautyAt(pos, level);
      return createMemory(villager, dayTime, outdoorBeauty);
   }

   private Optional<Optional<ActiveMemoryMoodModifier>> tryCreateBeautyMemory(
         CivilizedVillager villager,
         long dayTime,
         BeautyMap beautyMap,
         ServerLevel level,
         BlockPos pos) {
      Optional<Building> enclosingBuilding =
            ServerBuildingsStore.INSTANCE.findEnclosingBuilding(villager.blockPosition(), villager.level());
      if (enclosingBuilding.isEmpty())
         return Optional.empty();

      Optional<BuildingBeauty> buildingBeauty = beautyMap.getBuildingBeauty(enclosingBuilding.get(), level);
      if (buildingBeauty.isEmpty())
         return Optional.empty();

      enclosingBuilding.get().setLastKnownBeauty(buildingBeauty.get().getAverageRoomBeauty());

      Optional<RoomBeauty> enclosingRoomBeauty = buildingBeauty.get().findEnclosingRoom(pos);
      return enclosingRoomBeauty.map(roomBeauty -> createMemory(villager, dayTime, roomBeauty.value()));
   }

   private @NonNull Optional<ActiveMemoryMoodModifier> createMemory(
         CivilizedVillager villager,
         long dayTime,
         float beauty) {
      BeautyLevel beautyLevel = BeautyLevel.fromBeautyValue(beauty);
      if (beautyLevel == BeautyLevel.AVERAGE)
         return Optional.empty();

      // the most extreme place leaves the strongest impression, so milder places don't replace it until it's forgotten
      Optional<ActiveMemoryMoodModifier> current = villager.getMood().findMemory(this);
      if (current.isPresent() && Math.abs(current.get().value()) > Math.abs(beautyLevel.moodValue()))
         return Optional.empty();

      return Optional.of(create(beautyLevel, dayTime));
   }

   private ActiveMemoryMoodModifier create(BeautyLevel beautyLevel, long currentDayTime) {

      String translationKey = "villager.mood.modifier.surroundings." + beautyLevel.name().toLowerCase();
      return create(
            new CreateMemoryParams(
                  beautyLevel.moodValue(),
                  beautyLevel.memoryDays(),
                  Component.translatable(translationKey),
                  Component.translatable(translationKey + ".description")),
            currentDayTime);
   }
}
