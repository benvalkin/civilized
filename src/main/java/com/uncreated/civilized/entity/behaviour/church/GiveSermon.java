package com.uncreated.civilized.entity.behaviour.church;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;

import net.minecraft.server.level.ServerLevel;

public class GiveSermon extends AttendChurchEvent {

   private static final int MIN_FACING_TICKS = 2 * 20;
   private static final int MAX_FACING_TICKS = 5 * 20;

   /** The member of the congregation the priest is currently speaking to. */
   private @Nullable CivilizedVillager facing;
   private long faceNextTime;

   public GiveSermon(float speedModifier) {
      super(BehaviourStates.GIVING_SERMON, ChurchEventType.SERMON, speedModifier);
   }

   @Override
   protected boolean hasRole(CivilizedVillager villager, ActiveChurchEvent event) {
      return event.isPriest(villager.getVillagerId());
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      facing = null;
      faceNextTime = gameTime;
   }

   @Override
   protected Optional<CivilizedVillager> chooseWhoToFace(
         CivilizedVillager villager,
         ChurchBehaviour church,
         ActiveChurchEvent event,
         long gameTime) {
      if (gameTime >= faceNextTime) {
         List<CivilizedVillager> attendees = church.findPresentAttendees();
         if (attendees.isEmpty())
            facing = null;
         else
            facing = attendees.get(villager.getRandom().nextInt(attendees.size()));

         faceNextTime = gameTime + villager.getRandom().nextIntBetweenInclusive(MIN_FACING_TICKS, MAX_FACING_TICKS);
      }
      return Optional.ofNullable(facing);
   }
}
