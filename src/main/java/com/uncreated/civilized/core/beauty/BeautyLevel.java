package com.uncreated.civilized.core.beauty;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

@Accessors(fluent = true)
@Getter
public enum BeautyLevel {
   BREATHTAKING(100, 15, 7 / 24F),
   BEAUTIFUL(60, 10, 5 / 24F),
   CHARMING(30, 6, 3 / 24F),
   DECENT(20, 3, 2 / 24F),
   AVERAGE(-5, 0, 0),
   UNINVITING(-15, -2, 2 / 24F),
   UGLY(-30, -5, 3 / 24F),
   GHASTLY(-50, -8, 4 / 24F),
   HIDEOUS(Float.NEGATIVE_INFINITY, -12, 6 / 24F);

   private final float minBeauty;
   private final int moodValue;
   /** How long villagers remember surroundings like these. The more extreme they are, the longer. */
   private final float memoryDays;

   BeautyLevel(float minBeauty, int moodValue, float memoryDays) {
      this.minBeauty = minBeauty;
      this.moodValue = moodValue;
      this.memoryDays = memoryDays;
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
