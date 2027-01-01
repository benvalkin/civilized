package com.uncreated.civilized.core.recruitment;

import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public enum ImpressionRequirement {
   NOT_RECRUITABLE(Integer.MAX_VALUE, 0), LOW(10, 0.1F), MID(50, 0.03F), HIGH(85, 0.01F);

   private final int impressionRequired;
   private final float difficultyPerCitizen;

   ImpressionRequirement(int impressionRequired, float difficultyPerCitizen) {
      this.impressionRequired = impressionRequired;
      this.difficultyPerCitizen = difficultyPerCitizen;
   }
}
