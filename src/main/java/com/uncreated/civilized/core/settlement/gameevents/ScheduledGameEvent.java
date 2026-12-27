package com.uncreated.civilized.core.settlement.gameevents;

import java.util.Optional;

import net.minecraft.nbt.CompoundTag;

public record ScheduledGameEvent(String key, long executionDayTime) {

   private static final String FIELD_KEY = "key";
   private static final String FIELD_EXECUTION_DAY_TIME = "execution_day_time";

   public CompoundTag toNbt() {
      CompoundTag tag = new CompoundTag();
      tag.putString(FIELD_KEY, key);
      tag.putLong(FIELD_EXECUTION_DAY_TIME, executionDayTime);
      return tag;
   }

   /** @return empty if the tag is incomplete, in which case the event will simply be scheduled again. */
   public static Optional<ScheduledGameEvent> fromNbt(CompoundTag tag) {
      Optional<String> key = tag.getString(FIELD_KEY);
      Optional<Long> executionDayTime = tag.getLong(FIELD_EXECUTION_DAY_TIME);
      if (key.isEmpty() || executionDayTime.isEmpty())
         return Optional.empty();

      return Optional.of(new ScheduledGameEvent(key.get(), executionDayTime.get()));
   }
}
