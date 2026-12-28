package com.uncreated.civilized.core.settlement.visitor;

import lombok.Getter;

/** Categories of how attractive a settlement is to visitors. Controls how many visitors spawn, and which types. */
public enum AttractivenessBracket {
   DISMAL(0, 0.25f), LOW(6, 0.5f), MEDIUM(15, 0.8f), HIGH(30, 1.2f);

   private final int minAttractiveness;
   @Getter
   private final float averageDailyVisitors;

   AttractivenessBracket(int minAttractiveness, float averageDailyVisitors) {
      this.minAttractiveness = minAttractiveness;
      this.averageDailyVisitors = averageDailyVisitors;
   }

   public static AttractivenessBracket of(int attractiveness) {
      AttractivenessBracket bracket = DISMAL;
      for (AttractivenessBracket candidate : values()) {
         if (attractiveness >= candidate.minAttractiveness)
            bracket = candidate;
      }
      return bracket;
   }
}
