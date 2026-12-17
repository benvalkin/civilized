package com.uncreated.civilized.core.villagerinfo.skills;

import com.uncreated.civilized.entity.data.mood.MoodLevel;

/**
 * A collection of helper methods for applying modifications to the villager's work speed based on their mood.
 */
public final class MoodEffects {

   private MoodEffects() {
   }

   public static float moodMultiplier(MoodLevel moodLevel) {
      return switch (moodLevel) {
      case HAPPY -> 1.3f;
      case CONTENT -> 1.1f;
      case NEUTRAL -> 1.0f;
      case AGITATED -> 0.7f;
      case UNHAPPY -> 0.5f;
      };
   }

   /**
    * @param workTicks
    *           the number of ticks in between each work action (e.g. mining a block)
    * @param moodLevel
    *           the villager's current mood level
    * @return the number of ticks in between each work action after the mood multiplier is applied.
    */
   public static int applyMoodMultiplierToWorkTicks(int workTicks, MoodLevel moodLevel) {
      return Math.max(1, Math.round(workTicks / moodMultiplier(moodLevel)));
   }
}
