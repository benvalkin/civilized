package com.uncreated.civilized.entity.data.mood;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;

@Getter
@Accessors(fluent = true)
public class ActiveMemoryMoodModifier extends ActiveMoodModifier {

   private final long startDayTime;
   private final float daysToExpire;

   public ActiveMemoryMoodModifier(
         String key,
         int value,
         Component headline,
         Component description,
         long startDayTime,
         float daysToExpire) {
      super(key, value, false, headline, description);
      this.startDayTime = startDayTime;
      this.daysToExpire = daysToExpire;
   }
}
