package com.uncreated.civilized.core.beauty;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

public record BeautyValue(float value, int maxContribution) {

   public static final int UNCAPPED = Integer.MAX_VALUE;
   public static final BeautyValue NONE = new BeautyValue(0, 0);

   public static final Codec<BeautyValue> CODEC =
         RecordCodecBuilder.create(
               instance -> instance
                     .group(
                           Codec.floatRange(-1000, 1000).fieldOf("value").forGetter(BeautyValue::value),
                           ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("max_contribution", UNCAPPED)
                                 .forGetter(BeautyValue::maxContribution))
                     .apply(instance, BeautyValue::new));

   public BeautyValue {
      if (maxContribution < 0)
         throw new IllegalArgumentException("A beauty value's max contribution can't be negative: " + maxContribution);
   }
}
