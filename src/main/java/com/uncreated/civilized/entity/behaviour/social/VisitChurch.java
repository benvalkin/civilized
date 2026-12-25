package com.uncreated.civilized.entity.behaviour.social;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.uncreated.civilized.core.building.Building;
import com.uncreated.civilized.core.building.BuildingTypes;
import com.uncreated.civilized.core.building.ServerBuildingsStore;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;
import com.uncreated.civilized.entity.behaviour.VisitBuilding;
import com.uncreated.civilized.entity.data.mood.MoodModifiers;
import com.uncreated.civilized.entity.equipment.VillagerEquipment;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

public class VisitChurch extends VisitBuilding {

   private static final int MIN_LINGER_TICKS = 30 * 20;
   private static final int MAX_LINGER_TICKS = 60 * 20;

   public VisitChurch(float speedModifier) {
      super(
            BehaviourStates.VISITING_CHURCH,
            speedModifier,
            Duration.of(5, ChronoUnit.MINUTES),
            Duration.of(30, ChronoUnit.SECONDS));
   }

   @Override
   protected boolean checkExtraStartConditions(ServerLevel level, CivilizedVillager villager) {
      if (villager.getMood().hasMemory(MoodModifiers.Memory.VISITED_CHURCH))
         return false;

      return super.checkExtraStartConditions(level, villager);
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      villager.getEquipment().unequip(VillagerEquipment.COMBAT_SLOTS);
   }

   @Override
   protected List<Building> chooseBuildings(ServerLevel level, CivilizedVillager villager) {
      // visitors don't belong to a settlement, but can still visit the church of the one they're staying at
      UUID settlementId = villager.getInfo().getOwnOrHostSettlementId();
      if (settlementId == null)
         return List.of();

      return ServerBuildingsStore.INSTANCE.findForSettlement(settlementId)
            .stream()
            .filter(b -> b.getBuildingType().is(BuildingTypes.CHURCH))
            .sorted(Comparator.comparingInt(Building::getUpgradeLevel).reversed())
            .toList();
   }

   @Override
   protected int lingerTicks(CivilizedVillager villager, Building building) {
      return villager.getRandom().nextIntBetweenInclusive(MIN_LINGER_TICKS, MAX_LINGER_TICKS);
   }

   @Override
   public Component description() {
      return Component.translatable("villager.behaviour.visiting.geeneric.description", destinationBuilding.getBuildingType().translation());
   }
}
