package com.uncreated.civilized.entity.behaviour.church;

import java.util.Optional;

import com.uncreated.civilized.core.building.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.church.ChurchEventType;
import com.uncreated.civilized.core.building.entity.behaviour.ChurchBehaviour;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;

public class AttendSermon extends AttendChurchEvent {

   public AttendSermon(float speedModifier) {
      super(BehaviourStates.ATTENDING_SERMON, ChurchEventType.SERMON, speedModifier);
   }

   @Override
   protected boolean hasRole(CivilizedVillager villager, ActiveChurchEvent event) {
      return !event.isPriest(villager.getVillagerId());
   }

   @Override
   protected Optional<CivilizedVillager> chooseWhoToFace(
         CivilizedVillager villager,
         ChurchBehaviour church,
         ActiveChurchEvent event,
         long gameTime) {
      // todo: we really do not need to call this every tick - the priest is the same every time. Could we not save the
      // priest to the `ActiveChurchEvent` or the AttendChurchEvent behaviour? the priest should always be loaded.
      return LoadedVillagers.find(event.getPriestId());
   }
}
