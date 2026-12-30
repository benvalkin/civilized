package com.uncreated.civilized.entity.data.mood.modifiers.memory;

import java.util.Optional;

import org.jspecify.annotations.NonNull;
import com.uncreated.civilized.core.beauty.BeautyLevel;
import com.uncreated.civilized.core.beauty.ServerBeauty;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMemoryMoodModifier;
import com.uncreated.civilized.entity.data.mood.CreateMemoryParams;
import com.uncreated.civilized.entity.data.mood.MemoryMoodModifierFactory;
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
      float beauty = ServerBeauty.get(level).getBeautyAt(villager.blockPosition(), level);
      return createMemory(villager, dayTime, beauty);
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
