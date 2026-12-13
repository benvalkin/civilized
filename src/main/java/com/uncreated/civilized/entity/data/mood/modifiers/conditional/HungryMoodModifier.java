package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class HungryMoodModifier extends ConditionalMoodModifier {
   public HungryMoodModifier() {
      super("hungry");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {

      if (villager.getHunger().isHungry())
         return ActiveMoodModifier.of(key, -6, Component.translatable("villager.mood.modifier.hungry.hungry"));
      if (villager.getHunger().isVeryHungry())
         return ActiveMoodModifier.of(key, -12, Component.translatable("villager.mood.modifier.hungry.very_hungry"));
      if (villager.getHunger().isStarving())
         return ActiveMoodModifier.of(key, -20, Component.translatable("villager.mood.modifier.hungry.starving"));

      return ActiveMoodModifier.none();
   }
}
