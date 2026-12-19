package com.uncreated.civilized.core.settlement.tax;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;

@Getter
@Accessors(fluent = true)
public enum TaxRate {
   NONE(0f), LIGHT(0.6f), MODERATE(1f), HIGH(1.7f), EGREGIOUS(2.4f);

   private final float rateMultiplier;

   TaxRate(float rateMultiplier) {
      this.rateMultiplier = rateMultiplier;
   }

   public Component translation() {
      return Component.translatable("tax.rate." + this.name().toLowerCase());
   }
}
