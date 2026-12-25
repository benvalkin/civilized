package com.uncreated.civilized.entity;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.uncreated.civilized.core.building.entity.behaviour.church.ActiveChurchEvent;
import com.uncreated.civilized.core.building.entity.LoadedBuilding;
import com.uncreated.civilized.core.building.entity.LoadedBuildings;
import com.uncreated.civilized.core.building.entity.behaviour.church.ChurchBehaviour;

import lombok.Setter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

public class CitizenBehaviour extends VillagerRoleBehaviour {

   /**
    * The building ID of the Church that this villager is currently attending an event at. It does not need to be saved
    * because the church event sets it every tick interval.
    */
   @Setter
   private @Nullable UUID attendingChurchId;

   public CitizenBehaviour(CivilizedVillager villager) {
      super(villager);
   }

   public static Optional<CitizenBehaviour> tryGet(CivilizedVillager villager) {
      if (villager.getRoleBehaviour() instanceof CitizenBehaviour citizen)
         return Optional.of(citizen);

      return Optional.empty();
   }

   /**
    * The church at which this citizen should currently be attending an event at, whether as the priest or an attendee.
    */
   public Optional<ChurchBehaviour> findAttendedChurch() {
      if (attendingChurchId == null)
         return Optional.empty();

      Optional<LoadedBuilding> building = LoadedBuildings.checkLoaded(attendingChurchId);
      if (building.isEmpty() || !(building.get().getBehaviour() instanceof ChurchBehaviour church))
         return Optional.empty();

      @Nullable
      ActiveChurchEvent activeEvent = church.getActiveEvent();
      if (activeEvent == null)
         return Optional.empty();

      if (activeEvent.isParticipant(villager.getVillagerId()))
         return Optional.of(church);

      return Optional.empty();

   }

   @Override
   public void addAdditionalSaveData(CompoundTag compound) {

   }

   @Override
   public void readAdditionalSaveData(CompoundTag compound) {

   }

   @Override
   public void serverTick(ServerLevel level, long gameTime) {

   }
}
