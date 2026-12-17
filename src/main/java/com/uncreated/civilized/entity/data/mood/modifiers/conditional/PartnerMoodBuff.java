package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class PartnerMoodBuff extends ConditionalMoodModifier {
   public PartnerMoodBuff() {
      super("partner");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      // all partners think equally highly of each other for now
      if (villager.getInfo().isTaken())
         return ActiveMoodModifier.of(
               key,
               15,
               Component.translatable("villager.mood.modifier.partner"),
               Component.translatable("villager.mood.modifier.partner.description"));

      return ActiveMoodModifier.none();
   }
}
