package com.uncreated.civilized.entity.behaviour.church;

import java.util.Optional;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchEventType;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;
import com.uncreated.civilized.core.settlement.entity.LoadedVillagers;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.behaviour.BehaviourStates;

import net.minecraft.server.level.ServerLevel;

public class AttendSermon extends AttendChurchEvent {

   private @Nullable CivilizedVillager priest;

   public AttendSermon(float speedModifier) {
      super(BehaviourStates.ATTENDING_SERMON, ChurchEventType.SERMON, speedModifier);
   }

   @Override
   protected boolean hasRole(CivilizedVillager villager, ActiveChurchEvent event) {
      return !event.isPriest(villager.getVillagerId());
   }

   @Override
   protected void start(ServerLevel level, CivilizedVillager villager, long gameTime) {
      super.start(level, villager, gameTime);
      priest = null;
   }

   @Override
   protected Optional<CivilizedVillager> chooseWhoToFace(
         CivilizedVillager villager,
         ChurchBehaviour church,
         ActiveChurchEvent event,
         long gameTime) {
      // the priest may load later than this villager, or come back as a new entity after being unloaded, so we need to
      // check for the priest every tick
      if (priest == null || priest.isRemoved())
         priest = LoadedVillagers.find(event.getPriestId()).orElse(null);

      return Optional.ofNullable(priest);
   }
}
