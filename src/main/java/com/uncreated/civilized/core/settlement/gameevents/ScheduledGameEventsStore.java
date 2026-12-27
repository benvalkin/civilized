package com.uncreated.civilized.core.settlement.gameevents;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public class ScheduledGameEventsStore {

   private static final String FIELD_EVENTS = "events";

   private final Map<String, ScheduledGameEvent> scheduled;
   private final Random random;

   public ScheduledGameEventsStore() {
      this.scheduled = new HashMap<>();
      this.random = new Random();
   }

   public CompoundTag toNbt() {
      ListTag events = new ListTag();
      for (ScheduledGameEvent event : scheduled.values())
         events.add(event.toNbt());

      CompoundTag tag = new CompoundTag();
      tag.put(FIELD_EVENTS, events);
      return tag;
   }

   public static ScheduledGameEventsStore fromNbt(CompoundTag tag) {
      ScheduledGameEventsStore store = new ScheduledGameEventsStore();
      for (Tag t : tag.getListOrEmpty(FIELD_EVENTS)) {
         if (t instanceof CompoundTag eventTag)
            ScheduledGameEvent.fromNbt(eventTag).ifPresent(event -> store.scheduled.put(event.key(), event));
      }
      return store;
   }

   public void scheduleNewEvent(PeriodicEvent event, PeriodicEvent.TriggerDay nextEvent, long currentDayTime) {
      long startOfDay = currentDayTime - currentDayTime % 24000;
      long nextTiggerDayTime =
            startOfDay + nextEvent.daysUntilEvent() * 24000L
                  + random.nextLong(nextEvent.minTriggerDayTime(), nextEvent.maxTriggerDayTime());
      ScheduledGameEvent scheduledPeriodicEvent = new ScheduledGameEvent(event.key, nextTiggerDayTime);
      scheduled.put(event.key, scheduledPeriodicEvent);
   }

   public void discontinueEvent(PeriodicEvent event) {
      scheduled.remove(event.key);
   }

   public boolean hasScheduledEvent(PeriodicEvent event) {
      return scheduled.containsKey(event.key);
   }

   public boolean isTimeToTrigger(PeriodicEvent event, long currentDayTime) {
      @Nullable
      ScheduledGameEvent scheduledEvent = scheduled.get(event.key);
      if (scheduledEvent == null)
         return false;

      return currentDayTime >= scheduledEvent.executionDayTime();
   }

   /** An event is overdue if the day it was scheduled for has passed. */
   public boolean isOverdue(PeriodicEvent event, long currentDayTime) {
      @Nullable
      ScheduledGameEvent scheduledEvent = scheduled.get(event.key);
      if (scheduledEvent == null)
         return false;

      long currentDay = currentDayTime / 24000;
      long executionDay = scheduledEvent.executionDayTime() / 24000;
      return currentDay > executionDay;
   }
}
