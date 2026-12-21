package com.uncreated.civilized.entity.data.mood.modifiers.conditional;

import java.util.Optional;

import com.uncreated.civilized.entity.CivilizedVillager;
import com.uncreated.civilized.entity.data.mood.ActiveMoodModifier;
import com.uncreated.civilized.entity.data.mood.ConditionalMoodModifier;
import net.minecraft.network.chat.Component;

public class InjuredMoodDebuff extends ConditionalMoodModifier {

   private static final float INJURED_BELOW_HEALTH = 15;
   private static final float SEVERELY_INJURED_BELOW_HEALTH = 7;

   public InjuredMoodDebuff() {
      super("injured");
   }

   @Override
   public Optional<ActiveMoodModifier> checkActive(CivilizedVillager villager, long dayTime) {
      float health = villager.getHealth();

      if (health < SEVERELY_INJURED_BELOW_HEALTH)
         return ActiveMoodModifier.of(
               key,
               -20,
               Component.translatable("villager.mood.modifier.injured.severely_injured"),
               Component.translatable("villager.mood.modifier.injured.severely_injured.description"));
      if (health < INJURED_BELOW_HEALTH)
         return ActiveMoodModifier.of(
               key,
               -12,
               Component.translatable("villager.mood.modifier.injured.injured"),
               Component.translatable("villager.mood.modifier.injured.injured.description"));
      if (health < villager.getMaxHealth())
         return ActiveMoodModifier.of(
               key,
               -5,
               Component.translatable("villager.mood.modifier.injured.hurt"),
               Component.translatable("villager.mood.modifier.injured.hurt.description"));

      return ActiveMoodModifier.none();
   }
}
