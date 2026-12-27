package com.uncreated.civilized.core.settlement.gameevents;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;

public class ScheduledGameEventsStore {

   private final Map<String, ScheduledPeriodicEvent> scheduled;
   private final Random random;

   private ScheduledGameEventsStore() {
      this.scheduled = new HashMap<>();
      this.random = new Random();
   }

   public CompoundTag toNbt() {
      return new CompoundTag();
   }

   public static ScheduledGameEventsStore fromNbt(CompoundTag tag) {
      return new ScheduledGameEventsStore();
   }

   public void scheduleNewEvent(PeriodicEvent event, PeriodicEvent.TriggerDay nextEvent, long currentDayTime) {
      long nextTiggerDayTime =
            currentDayTime + nextEvent.daysUntilEvent() * 24000L
                  + random.nextLong(nextEvent.minTriggerDayTime(), nextEvent.minTriggerDayTime());
      ScheduledPeriodicEvent scheduledPeriodicEvent = new ScheduledPeriodicEvent(event.key, nextTiggerDayTime);
      scheduled.put(event.key, scheduledPeriodicEvent);
   }

   public void cancelEvent(PeriodicEvent event) {
      scheduled.remove(event.key);
   }

   public boolean hasScheduledEvent(PeriodicEvent event) {
      return scheduled.containsKey(event.key);
   }

   public boolean isTimeToTrigger(PeriodicEvent event, long currentDayTime) {
      @Nullable ScheduledPeriodicEvent scheduledEvent = scheduled.get(event.key);
      if (scheduledEvent == null)
         return false;

      return currentDayTime >= scheduledEvent.executionDayTime();
   }
}
