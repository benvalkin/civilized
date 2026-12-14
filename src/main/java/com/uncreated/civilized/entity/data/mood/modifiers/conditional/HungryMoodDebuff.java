package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class HungryMoodDebuff extends ConditionalMoodModifier {
   public HungryMoodDebuff() {
      super("hungry");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (villager.getHunger().isStarving())
         return ActiveMoodModifier.of(
               key,
               -20,
               Component.translatable("villager.mood.modifier.hungry.starving"),
               Component.translatable("villager.mood.modifier.hungry.starving.description"));
      if (villager.getHunger().isVeryHungry())
         return ActiveMoodModifier.of(
               key,
               -12,
               Component.translatable("villager.mood.modifier.hungry.very_hungry"),
               Component.translatable("villager.mood.modifier.hungry.very_hungry.description"));
      if (villager.getHunger().isHungry())
         return ActiveMoodModifier.of(
               key,
               -6,
               Component.translatable("villager.mood.modifier.hungry.hungry"),
               Component.translatable("villager.mood.modifier.hungry.hungry.description"));

      return ActiveMoodModifier.none();
   }
}
