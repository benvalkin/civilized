package com.uncreated.civilized.core.settlement.gameevents;

import java.util.LinkedList;
import java.util.List;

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

         if (eventsStore.isTimeToTrigger(event, dayTime)) {
            if (event.canBegin(settlement, dayTime)) {
               event.trigger(settlement, dayTime);
               eventsStore.discontinueEvent(event);
               ServerSettlementsStore.INSTANCE.setDirty();
            }
         }
      }
   }
}
