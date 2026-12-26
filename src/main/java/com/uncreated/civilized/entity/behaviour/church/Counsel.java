package com.uncreated.civilized.entity.behaviour.church;

import java.util.Optional;

import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;

public class Counsel extends AttendChurchEvent {

   public Counsel(float speedModifier) {
      super(BehaviourStates.COUNSELLING, ChurchEventType.COUNSELLING, speedModifier);
   }

   @Override
   protected boolean hasRole(CivilizedVillager villager, ActiveChurchEvent event) {
      return event.isParticipant(villager.getVillagerId());
   }

   @Override
   protected Optional<CivilizedVillager> chooseWhoToFace(
         CivilizedVillager villager,
         ChurchBehaviour church,
         ActiveChurchEvent event,
         long gameTime) {
      // the priest and the attendee simply look at each other
      if (event.isPriest(villager.getVillagerId()))
         return church.findPresentAttendees().stream().findFirst();

      return LoadedVillagers.find(event.getPriestId());
   }
}
