package com.uncreated.civilized.core.settlement.gameevents;

import java.util.Optional;
import java.util.Random;

import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import lombok.Getter;

public abstract class PeriodicEvent {

   @Getter
   protected final String key;
   protected final int earliestTriggerTime;
   protected final int latestTriggerTime;

   protected final Random random;

   public PeriodicEvent(String key, int earliestTriggerTime, int latestTriggerTime) {
      this.key = key;
      this.earliestTriggerTime = earliestTriggerTime;
      this.latestTriggerTime = latestTriggerTime;
      this.random = new Random();
   }

   public abstract TriggerDay scheduleNextTriggerDay();

   public record TriggerDay(int daysUntilEvent, long minTriggerDayTime, long maxTriggerDayTime) {

   }

   public boolean isWithinTriggerTimes(long dayTime) {
      long timeOfDay = dayTime % 24000;
      return timeOfDay >= earliestTriggerTime && timeOfDay < latestTriggerTime;
   }

   /**
    * If an event was overdue because its orchestrator temporarily stopped ticking, you can schedule a new time to
    * trigger the event as soon as the orchestrator starts ticking again. A 0-day extension schedules the event for
    * later today. Alternatively, you can return {@link Optional#empty()} to cancel the overdue event completely.
    */
   public abstract Optional<TriggerDay> scheduleOverdueExtension();

   public abstract boolean canBegin(LoadedSettlement settlement, long dayTime);

   public abstract void trigger(LoadedSettlement settlement, long dayTime);

}
