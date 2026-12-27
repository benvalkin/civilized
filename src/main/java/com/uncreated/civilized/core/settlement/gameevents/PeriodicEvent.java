package com.uncreated.civilized.core.settlement.gameevents;

import java.util.Random;

import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import lombok.Getter;

public abstract class PeriodicEvent {

   @Getter
   protected final String key;

   protected final Random random;

   public PeriodicEvent(String key) {
      this.key = key;
      this.random = new Random();
   }

   public abstract TriggerDay scheduleNextTriggerDay();

   public record TriggerDay(int daysUntilEvent, long minTriggerDayTime, long maxTriggerDayTime) {

   }

   public abstract boolean canBegin(LoadedSettlement settlement, long dayTime);

   public abstract void trigger(LoadedSettlement settlement, long dayTime);

}
