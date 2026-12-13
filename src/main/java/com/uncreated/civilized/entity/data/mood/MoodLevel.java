package com.uncreated.civilized.entity.data.mood;

import net.minecraft.network.chat.Component;

public enum MoodLevel {

   HAPPY, CONTENT, NEUTRAL, AGITATED, UNHAPPY;

   public static MoodLevel fromMoodValue(int moodValue) {
      if (moodValue >= 80)
         return HAPPY;
      else if (moodValue >= 60)
         return CONTENT;
      else if (moodValue >= 45)
         return NEUTRAL;
      else if (moodValue >= 30)
         return AGITATED;
      else
         return UNHAPPY;
   }

   public Component translation() {
      return Component.translatable("villager.mood.level." + this.name().toLowerCase());
   }
}
