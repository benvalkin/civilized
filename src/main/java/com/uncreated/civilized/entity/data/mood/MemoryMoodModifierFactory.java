package com.uncreated.civilized.entity.data.mood;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;

@Accessors(fluent = true)
public class MemoryMoodModifierFactory {
   @Getter
   private final String key;
   private final int value;
   private final Component translation;
   private final float daysToExpire;

   public MemoryMoodModifierFactory(String key, int value, Component translation, float daysToExpire) {
      this.key = key;
      this.value = value;
      this.translation = translation;
      this.daysToExpire = daysToExpire;
   }

   public ActiveMemoryMoodModifier create(long currentDayTime) {
      return new ActiveMemoryMoodModifier(key, value, translation, currentDayTime, daysToExpire);
   }
}
