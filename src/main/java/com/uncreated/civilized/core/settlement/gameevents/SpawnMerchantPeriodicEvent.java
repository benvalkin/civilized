package com.uncreated.civilized.core.settlement.gameevents;

import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.entity.LoadedBuildings;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;

import net.minecraft.server.level.ServerLevel;

public class SpawnMerchantPeriodicEvent extends PeriodicEvent {

   private static final int EARLIEST_ARRIVAL_TIME = WorkShift.CLOCK_7AM;
   private static final int LATEST_ARRIVAL_TIME = WorkShift.CLOCK_3PM;

   public SpawnMerchantPeriodicEvent() {
      super("spawn_merchant");
   }

   @Override
   public TriggerDay scheduleNextTriggerDay() {
      return new TriggerDay(random.nextInt(3, 6), EARLIEST_ARRIVAL_TIME, LATEST_ARRIVAL_TIME);
   }

   @Override
   public boolean canBegin(LoadedSettlement settlement, long dayTime) {
      // an overdue merchant (e.g. nobody was near the settlement) waits for the next morning, because visitors who
      // arrive at night leave immediately
      long timeOfDay = dayTime % 24000;
      if (timeOfDay < EARLIEST_ARRIVAL_TIME || timeOfDay >= LATEST_ARRIVAL_TIME)
         return false;

      return ServerBuildingsStore.INSTANCE.findTownSquare(settlement.getSettlement().getSettlementId())
            .flatMap(LoadedBuildings::checkLoaded)
            .isPresent();
   }

   @Override
   public void trigger(LoadedSettlement settlement, long dayTime) {
      settlement.getBehaviour()
            .getVisitorManager()
            .spawnVisitor((ServerLevel) settlement.getLevel(), VillagerNpcRoles.MERCHANT, null);
   }
}
