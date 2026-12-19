package com.uncreated.civilized.core.settlement.visitor;

/** Categories of how attractive a settlement is to visitors. Controls which types of visitors spawn. */
public enum AttractivenessBracket {
   LOW(0), MEDIUM(15), HIGH(30);

   private final int minAttractiveness;

   AttractivenessBracket(int minAttractiveness) {
      this.minAttractiveness = minAttractiveness;
   }

   public static AttractivenessBracket of(int attractiveness) {
      AttractivenessBracket bracket = LOW;
      for (AttractivenessBracket candidate : values()) {
         if (attractiveness >= candidate.minAttractiveness)
            bracket = candidate;
      }
      return bracket;
   }
}
