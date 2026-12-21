package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class ChildMoodBuff extends ConditionalMoodModifier {
   public ChildMoodBuff() {
      super("child");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      // all partners think equally highly of each other for now
      if (villager.getInfo().isChild())
         return ActiveMoodModifier.of(
               key,
               20,
               Component.translatable("villager.mood.modifier.child"),
               Component.translatable("villager.mood.modifier.child.description"));

      return ActiveMoodModifier.none();
   }
}
