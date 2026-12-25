package com.uncreated.civilized.entity.data.mood;

import lombok.Getter;
import lombok.experimental.Accessors;

@Accessors(fluent = true)
public class MemoryMoodModifierFactory {
   @Getter
   protected final String key;

   public MemoryMoodModifierFactory(String key) {
      this.key = key;
   }

   public ActiveMemoryMoodModifier create(CreateMemoryParams params, long currentDayTime) {
      return new ActiveMemoryMoodModifier(
            key,
            params.moodValue(),
            params.headline(),
            params.description(),
            currentDayTime,
            params.daysToExpire());
   }
}
