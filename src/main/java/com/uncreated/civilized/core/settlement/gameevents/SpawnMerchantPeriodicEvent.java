package com.uncreated.civilized.core.settlement.gameevents;

import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;

public class SpawnMerchantPeriodicEvent extends PeriodicEvent {

   public SpawnMerchantPeriodicEvent() {
      super("spawn_merchant");
   }

   @Override
   public TriggerDay scheduleNextTriggerDay() {
      return new TriggerDay(random.nextInt(3, 6), WorkShift.CLOCK_7AM, WorkShift.CLOCK_3PM);
   }

   @Override
   public boolean canBegin(LoadedSettlement settlement) {
      return ServerBuildingsStore.INSTANCE.findTownSquare(settlement.getSettlement().getOwnerId()).isPresent();
   }
}
