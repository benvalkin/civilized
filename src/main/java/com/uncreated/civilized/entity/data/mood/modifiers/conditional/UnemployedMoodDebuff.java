package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.core.villagerinfo.VillagerNpcRoles;
import com.uncreated.civilized.core.villagerinfo.VillagerOccupations;
import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class UnemployedMoodDebuff extends ConditionalMoodModifier {
   public UnemployedMoodDebuff() {
      super("unemployed");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (villager.getInfo().getOccupation().is(VillagerOccupations.UNEMPLOYED)
            && villager.getInfo().getNpcRole().is(VillagerNpcRoles.CITIZEN) && !villager.getInfo().isChild()
            && !villager.getInfo().isHomemaker())
         return ActiveMoodModifier.of(
               key,
               -6,
               Component.translatable("villager.mood.modifier.unemployed"),
               Component.translatable("villager.mood.modifier.unemployed.description"));

      return ActiveMoodModifier.none();
   }
}
