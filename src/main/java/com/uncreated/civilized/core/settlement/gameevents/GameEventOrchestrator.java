package com.uncreated.civilized.core.settlement.gameevents;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

import com.uncreated.civilized.core.settlement.ServerSettlementsStore;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import net.minecraft.server.level.ServerLevel;

public class GameEventOrchestrator {
   private final LoadedSettlement settlement;
   private final List<PeriodicEvent> eventRegistry;

   public GameEventOrchestrator(LoadedSettlement settlement) {
      this.settlement = settlement;
      this.eventRegistry = new LinkedList<>();
      eventRegistry.add(new SpawnMerchantPeriodicEvent());
   }

   public void serverTick(ServerLevel level, long gameTime, long dayTime) {

      ScheduledGameEventsStore eventsStore = settlement.getSettlement().getState().getEventsStore();
      for (PeriodicEvent event : eventRegistry) {
         if (!eventsStore.hasScheduledEvent(event)) {
            if (event.canBegin(settlement, dayTime)) {
               PeriodicEvent.TriggerDay nextTriggerDay = event.scheduleNextTriggerDay();
               eventsStore.scheduleNewEvent(event, nextTriggerDay, dayTime);
               ServerSettlementsStore.INSTANCE.setDirty();
            }
         }

         if (eventsStore.isOverdue(event, dayTime)) {
            Optional<PeriodicEvent.TriggerDay> extendedTriggerDay = event.scheduleOverdueExtension();
            if (extendedTriggerDay.isPresent()) {
               eventsStore.scheduleNewEvent(event, extendedTriggerDay.get(), dayTime);
               ServerSettlementsStore.INSTANCE.setDirty();
            }
            else {
               eventsStore.discontinueEvent(event);
               ServerSettlementsStore.INSTANCE.setDirty();
               continue;
            }
         }

         if (eventsStore.isTimeToTrigger(event, dayTime) && event.isWithinTriggerTimes(dayTime)) {
            if (event.canBegin(settlement, dayTime)) {
               event.trigger(settlement, dayTime);
               eventsStore.discontinueEvent(event);
               ServerSettlementsStore.INSTANCE.setDirty();
            }
         }
      }
   }
}
