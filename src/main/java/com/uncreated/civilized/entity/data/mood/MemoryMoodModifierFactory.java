package com.uncreated.civilized.entity.data.mood;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;

@Accessors(fluent = true)
public class MemoryMoodModifierFactory {
   @Getter
   private final String key;
   @Getter
   private final int value;
   private final Component headline;
   private final Component description;
   private final float daysToExpire;

   public MemoryMoodModifierFactory(
         String key,
         int value,
         Component headline,
         Component description,
         float daysToExpire) {
      this.key = key;
      this.value = value;
      this.headline = headline;
      this.description = description;
      this.daysToExpire = daysToExpire;
   }

   public ActiveMemoryMoodModifier create(long currentDayTime) {
      return new ActiveMemoryMoodModifier(key, value, headline, description, currentDayTime, daysToExpire);
   }

   public ActiveMemoryMoodModifier create(long currentDayTime, int valueOverride) {
      return new ActiveMemoryMoodModifier(key, valueOverride, headline, description, currentDayTime, daysToExpire);
   }

   public ActiveMemoryMoodModifier create(
         long currentDayTime,
         int valueOverride,
         Component headlineOverride, Component descriptionOverride) {
      return new ActiveMemoryMoodModifier(key, valueOverride, headlineOverride, descriptionOverride, currentDayTime, daysToExpire);
   }
}
