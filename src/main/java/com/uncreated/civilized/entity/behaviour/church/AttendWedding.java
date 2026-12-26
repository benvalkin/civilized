package com.uncreated.civilized.entity.behaviour.church;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.building.entity.behaviour.church.wedding.ActiveWedding;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;

/** Used by everyone at a wedding: the priest, the couple and their guests. */
public class AttendWedding extends AttendChurchEvent {

   private static final int PRIEST_FACING_TICKS = 3 * 20;

   public AttendWedding(float speedModifier) {
      super(BehaviourStates.ATTENDING_WEDDING, ChurchEventType.WEDDING, speedModifier);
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
      List<UUID> couple = ((ActiveWedding) event).getCoupleIds();

      // the priest speaks to each of the couple in turn
      if (event.isPriest(villager.getVillagerId()))
         return LoadedVillagers.find(couple.get((int) (gameTime / PRIEST_FACING_TICKS % couple.size())));

      // the couple look at each other once the wedding begins
      if (event.hasBegun() && couple.contains(villager.getVillagerId())) {
         boolean isFirst = couple.getFirst().equals(villager.getVillagerId());
         return LoadedVillagers.find(isFirst ? couple.getLast() : couple.getFirst());
      }

      return LoadedVillagers.find(event.getPriestId());
   }
}
