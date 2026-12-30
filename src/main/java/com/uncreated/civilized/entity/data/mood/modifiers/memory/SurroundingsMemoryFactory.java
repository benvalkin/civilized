package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import com.uncreated.civilized.core.beauty.BeautyLevel;
import com.uncreated.civilized.core.beauty.ServerBeauty;
import com.uncreated.civilized.core.building.bounds.detection.BoundsDetector;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** How beautiful or ugly the places are that a villager has recently been to. Only covers outdoor places for now. */
public class SurroundingsMemoryFactory extends MemoryMoodModifierFactory implements IAutoStartMemory {

   public SurroundingsMemoryFactory() {
      super("surroundings");
   }

   public ActiveMemoryMoodModifier create(BeautyLevel beautyLevel, long currentDayTime) {
      String translationKey = "villager.mood.modifier.surroundings." + beautyLevel.name().toLowerCase();
      return create(
            new CreateMemoryParams(
                  beautyLevel.moodValue(),
                  beautyLevel.memoryDays(),
                  Component.translatable(translationKey),
                  Component.translatable(translationKey + ".description")),
            currentDayTime);
   }

   @Override
   public Optional<ActiveMemoryMoodModifier> tryStart(CivilizedVillager villager, long dayTime) {

      ServerLevel level = (ServerLevel) villager.level();
      BlockPos pos = villager.blockPosition();
      if (!BoundsDetector.isOutside(level, pos))
         return Optional.empty();

      BeautyLevel beautyLevel = BeautyLevel.fromBeautyValue(ServerBeauty.get(level).getBeautyAt(pos, level));
      if (beautyLevel == BeautyLevel.AVERAGE)
         return Optional.empty();

      // the most extreme place leaves the strongest impression, so milder places don't replace it until it's forgotten
      Optional<ActiveMemoryMoodModifier> current = villager.getMood().findMemory(this);
      if (current.isPresent() && Math.abs(current.get().value()) > Math.abs(beautyLevel.moodValue()))
         return Optional.empty();

      return Optional.of(create(beautyLevel, dayTime));
   }
}
