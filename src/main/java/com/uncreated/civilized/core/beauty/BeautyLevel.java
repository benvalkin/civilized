package com.uncreated.civilized.core.beauty;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

@Accessors(fluent = true)
@Getter
public enum BeautyLevel {
   BREATHTAKING(100, 15),
   BEAUTIFUL(60, 10),
   CHARMING(30, 6),
   DECENT(20, 3),
   AVERAGE(-5, 0),
   UNINVITING(-15, -2),
   UGLY(-30, -4),
   GHASTLY(-50, -7),
   HIDEOUS(Float.NEGATIVE_INFINITY, -12);

   private final float minBeauty;
   private final int moodValue;

   BeautyLevel(float minBeauty, int moodValue) {
      this.minBeauty = minBeauty;
      this.moodValue = moodValue;
   }

   public static BeautyLevel fromBeautyValue(float beauty) {
      for (BeautyLevel level : values()) {
         if (beauty >= level.minBeauty)
            return level;
      }

      return HIDEOUS;
   }

   public MutableComponent translation() {
      return Component.translatable("beauty.level." + name().toLowerCase());
   }
}
