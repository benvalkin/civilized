package com.uncreated.civilized.entity.data.mood;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

@Getter
@Accessors(fluent = true)
public class ActiveMemoryMoodModifier extends ActiveMoodModifier {

   public static final Codec<ActiveMemoryMoodModifier> CODEC =
         RecordCodecBuilder.create(
               instance -> instance
                     .group(
                           Codec.STRING.fieldOf("key").forGetter(ActiveMemoryMoodModifier::key),
                           Codec.INT.fieldOf("value").forGetter(ActiveMemoryMoodModifier::value),
                           ComponentSerialization.CODEC.fieldOf("headline")
                                 .forGetter(ActiveMemoryMoodModifier::headline),
                           ComponentSerialization.CODEC.fieldOf("description")
                                 .forGetter(ActiveMemoryMoodModifier::description),
                           Codec.LONG.fieldOf("start_day_time").forGetter(ActiveMemoryMoodModifier::startDayTime),
                           Codec.FLOAT.fieldOf(
                                 "days_to_expire").forGetter(ActiveMemoryMoodModifier::daysToExpire))
                     .apply(instance, ActiveMemoryMoodModifier::new));

   private final long startDayTime;
   private final float daysToExpire;

   public ActiveMemoryMoodModifier(
         String key,
         int value,
         Component headline,
         Component description,
         long startDayTime,
         float daysToExpire) {
      super(key, value, headline, description, -1, startDayTime + (long) (daysToExpire * 24000L));
      this.startDayTime = startDayTime;
      this.daysToExpire = daysToExpire;
   }
}
