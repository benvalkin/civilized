package com.uncreated.civilized.core.settlement.gameevents;

import java.util.Optional;

import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.core.building.entity.LoadedBuildings;
import com.uncreated.civilized.core.settlement.entity.LoadedSettlement;
import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.core.villagerinfo.workshift.WorkShift;
import net.minecraft.server.level.ServerLevel;

public class SpawnMerchantPeriodicEvent extends PeriodicEvent {

   public SpawnMerchantPeriodicEvent() {
      super("spawn_merchant", WorkShift.CLOCK_7AM, WorkShift.CLOCK_3PM);
   }

   @Override
   public TriggerDay scheduleNextTriggerDay() {
      return new TriggerDay(random.nextInt(2, 6), earliestTriggerTime, latestTriggerTime);
   }

   @Override
   public Optional<TriggerDay> scheduleOverdueExtension() {
      return Optional.of(new TriggerDay(0, earliestTriggerTime, latestTriggerTime));
   }

   @Override
   public boolean canBegin(LoadedSettlement settlement, long dayTime) {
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
